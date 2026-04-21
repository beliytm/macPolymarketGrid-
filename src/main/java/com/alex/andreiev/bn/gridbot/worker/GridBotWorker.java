package com.alex.andreiev.bn.gridbot.worker;

import com.alex.andreiev.bn.gridbot.polymarket.ClobPublicClient;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import com.alex.andreiev.bn.gridbot.service.OrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.PublishSubject;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import modules.AppConfigurationServiceModule;
import modules.EventsModule;
import modules.GridBotRepositoryModule;
import modules.GridLevelModule;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.NotificationModule;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;
import modules.TradingUtilsModule;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static modules.MathUtilsModule.getDecimal;

@Log4j2
public class GridBotWorker {

    private ScheduledExecutorService executorService;
    private final ClobPublicClient clobPublic;
    private final OrderService orderService;
    private final GridBotRepositoryModule gridBotRepository;
    private final AppConfigurationServiceModule appConfigurationService;
    private int intervalInMs;
    private ScheduledFuture<?> future;
    @Getter
    private final GridBotDb bot;
    private List<GridLevelModule> gridLevels;
    private final boolean isGUI;
    public static final BigDecimal DELTA = getDecimal(0.1);
    private final SimpleDoubleProperty currentAssetPrice = new SimpleDoubleProperty();
    private final int assetScale;
    private final Symbol gridSymbol;

    private int reconnectAttempts = 0;
    private static final long RECONNECT_DELAY_MS = 3000;
    private static final long MAX_RECONNECT_DELAY_MS = 30000;
    private static final int MAX_TRACKED_ORDERS = 1000;
    private final Set<Long> failedSellOrderCreations = Collections.synchronizedSet(
        Collections.newSetFromMap(new LinkedHashMap<Long, Boolean>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, Boolean> eldest) {
                return size() > MAX_TRACKED_ORDERS;
            }
        })
    );
    private final Set<Long> processedBuyOrders = Collections.synchronizedSet(
        Collections.newSetFromMap(new LinkedHashMap<Long, Boolean>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, Boolean> eldest) {
                return size() > MAX_TRACKED_ORDERS;
            }
        })
    );

    @Getter
    private final PublishSubject<EventsModule.BotOrdersUpdatedEvent> orderObservable = PublishSubject.create();
    private Disposable onOrderEventsDescriptor;
    /** Редкий INFO о mid / полосе сетки (чтобы не засорять лог каждый тик). */
    private long lastGridDiagnosticLogMs = 0;
    private static final long GRID_DIAGNOSTIC_LOG_INTERVAL_MS = 25_000;
    /** Редко: BUY не ушёл на биржу, потому что уже есть в локальном кэше открытых. */
    private long lastSkipDueOpenOrderLogMs = 0;
    private static final long SKIP_OPEN_ORDER_LOG_INTERVAL_MS = 30_000;

    public GridBotWorker(GridBotDb bot,
                        ClobPublicClient clobPublic,
                        OrderService orderService,
                        GridBotRepositoryModule gridBotRepository,
                        AppConfigurationServiceModule appConfigurationService,
                        int intervalInMs,
                        boolean isGUI) {
        this.bot = bot;
        this.isGUI = isGUI;
        this.clobPublic = clobPublic;
        this.orderService = orderService;
        this.gridBotRepository = gridBotRepository;
        this.appConfigurationService = appConfigurationService;
        this.intervalInMs = intervalInMs;
        this.gridSymbol = PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
        this.assetScale = gridSymbol.getQuotePrecision();
        this.executorService = Executors.newSingleThreadScheduledExecutor();
        setupGrid();
    }

    private void setupGrid() {
        try {
            if (bot.getSerializedGridLevels() != null) {
                ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

                this.gridLevels = mapper.readValue(bot.getSerializedGridLevels(),
                    new TypeReference<List<GridLevelModule>>() {});

                if (this.gridLevels == null || this.gridLevels.isEmpty()) {
                    throw new IllegalStateException("Deserialized grid levels list is empty");
                }
            } else {
                calculateNewGridLevels();
            }
        } catch (Exception e) {
            NotificationModule.handleError("Failed to deserialize grid levels, recalculating: "
                + e.getMessage(), false);
            calculateNewGridLevels();
        }
    }

    private void calculateNewGridLevels() {
        this.gridLevels = TradingUtilsModule.calculateGridLevels(
            Boolean.TRUE.equals(bot.getLinearGrid()),
            Boolean.TRUE.equals(bot.getUniformInvestment()),
            bot.getStartPrice(),
            bot.getEndPrice(),
            bot.getGridsCount(),
            bot.getInvestmentSum(),
            appConfigurationService.getGridMultiplier(),
            18.38,
            gridSymbol
        );
    }

    public void setInvestmentSum(double investmentSum) {
        this.gridLevels = TradingUtilsModule.calculateGridLevels(
            Boolean.TRUE.equals(bot.getLinearGrid()),
            Boolean.TRUE.equals(bot.getUniformInvestment()),
            bot.getStartPrice(),
            bot.getEndPrice(),
            bot.getGridsCount(),
            investmentSum,
            appConfigurationService.getGridMultiplier(),
            18.38,
            gridSymbol
        );
    }

    public void start() {
        if (future != null && !future.isCancelled()) {
            throw new RuntimeException(String.format("The bot %s is already running", bot.getTradingPair()));
        }
        if (executorService.isShutdown() || executorService.isTerminated()) {
            this.executorService = Executors.newSingleThreadScheduledExecutor();
        }
        future = executorService.scheduleWithFixedDelay(this::doWork, 0,
            intervalInMs, TimeUnit.MILLISECONDS);
        this.onOrderEventsDescriptor = subscribeOnOrderEvents();
        log.info("The bot for {} started.", bot.getTradingPair());
        if (!gridLevels.isEmpty()) {
            String gridSummary = String.format(
                "Bot id=%d сетка: %d уровней, цены от %s до %s (лимитный BUY — реже в статусе: mid, полоса, цена лимита)",
                bot.getId(), gridLevels.size(),
                gridLevels.get(0).getPrice().toPlainString(),
                gridLevels.get(gridLevels.size() - 1).getPrice().toPlainString());
            log.info(gridSummary);
            NotificationModule.appendStatusInfo(gridSummary);
        }
    }

    public void stop() {
        if (future == null || future.isCancelled()) {
            log.info("The bot {} is already stopped", bot.getTradingPair());
            return;
        }

        future.cancel(true);
        executorService.shutdown();
        onOrderEventsDescriptor.dispose();
        orderObservable.onComplete();
        log.info("The bot for {} stopped.", bot.getTradingPair());
    }

    private void doWork() {
        try {
            if (!bot.isPolymarket()) {
                log.warn("Bot {} is not a Polymarket bot — skipping", bot.getId());
                return;
            }
            double midYes = clobPublic.getMidpoint(bot.getClobYesTokenId());
            double midNo = clobPublic.getMidpoint(bot.getClobNoTokenId());
            // На Polymarket YES+NO ≈ 1 → среднее (midYes+midNo)/2 почти всегда ~0.5 и не совпадает с графиком «% YES».
            // Для UI и нереализ. PnL используем mid YES — как на сайте по исходу «Yes».
            double display = midYes;
            if (isGUI) {
                Platform.runLater(() -> currentAssetPrice.setValue(display));
            } else {
                currentAssetPrice.setValue(display);
            }

            processLeg(bot.getClobYesTokenId(), midYes);
            processLeg(bot.getClobNoTokenId(), midNo);

            if (reconnectAttempts > 0) {
                log.info("Bot id: {}, market: {} — connection restored after {} attempts",
                    bot.getId(), bot.getTradingPair(), reconnectAttempts);
                NotificationModule.handleInfo(String.format("Bot id: %d, market: %s — connection restored after %d attempts",
                    bot.getId(), bot.getTradingPair(), reconnectAttempts));
            }
            reconnectAttempts = 0;

        } catch (Exception e) {
            handleConnectionError(e);
        }
    }

    private void handleConnectionError(Exception e) {
        reconnectAttempts++;
        String errorMessage = String.format("Bot id: %d, market: %s. Connection error (attempt %d): %s",
            bot.getId(), bot.getTradingPair(), reconnectAttempts, e.getMessage());
        log.warn("{} — will retry...", errorMessage);
        if (reconnectAttempts % 5 == 1) {
            NotificationModule.handleWarning(errorMessage, false);
        }
        long delay = Math.min(RECONNECT_DELAY_MS * reconnectAttempts, MAX_RECONNECT_DELAY_MS);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean shouldEmitGridDiagnostic() {
        long t = System.currentTimeMillis();
        if (t - lastGridDiagnosticLogMs < GRID_DIAGNOSTIC_LOG_INTERVAL_MS) {
            return false;
        }
        lastGridDiagnosticLogMs = t;
        return true;
    }

    private static String shortToken(String tokenId) {
        if (tokenId == null || tokenId.length() <= 12) {
            return tokenId;
        }
        return tokenId.substring(0, 6) + "…" + tokenId.substring(tokenId.length() - 4);
    }

    private void processLeg(String outcomeTokenId, double midPrice) throws Exception {
        var currentPrice = getDecimal(midPrice);
        if (currentPrice.doubleValue() <= 0) {
            return;
        }
        var currentPriceDelta = currentPrice
            .divide(new BigDecimal(100), assetScale, RoundingMode.HALF_DOWN)
            .multiply(DELTA);

        var firstGridCheck = gridLevels.get(0).price.subtract(currentPriceDelta);
        if (firstGridCheck.compareTo(currentPrice) > 0) {
            if (shouldEmitGridDiagnostic()) {
                String msg = String.format(
                    "Bot id=%d %s: mid=%s — ниже порога входа в сетку (нужно mid ≥ ~%s). BUY когда mid поднимется.",
                    bot.getId(), shortToken(outcomeTokenId), Double.toString(midPrice), firstGridCheck.toPlainString());
                log.info(msg);
                NotificationModule.appendStatusInfo(msg);
            }
            return;
        }

        GridLevelModule currentLevel = null;
        int levelIdx = -1;
        for (int i = 0; i < gridLevels.size(); i++) {
            if (currentPrice.compareTo(gridLevels.get(i).price) >= 0
                && (i == gridLevels.size() - 1 || currentPrice.compareTo(gridLevels.get(i + 1).price) <= 0)) {
                currentLevel = gridLevels.get(i);
                levelIdx = i;
                break;
            }
        }
        if (currentLevel == null) {
            if (shouldEmitGridDiagnostic()) {
                String msg = String.format(
                    "Bot id=%d %s: mid=%s — вне полос сетки (уровни от %s до %s).",
                    bot.getId(), shortToken(outcomeTokenId), Double.toString(midPrice),
                    gridLevels.get(0).getPrice().toPlainString(),
                    gridLevels.get(gridLevels.size() - 1).getPrice().toPlainString());
                log.info(msg);
                NotificationModule.appendStatusInfo(msg);
            }
            return;
        }
        if (shouldEmitGridDiagnostic()) {
            String band;
            if (levelIdx >= 0 && levelIdx < gridLevels.size() - 1) {
                band = "[" + gridLevels.get(levelIdx).getPrice().toPlainString() + " ; "
                    + gridLevels.get(levelIdx + 1).getPrice().toPlainString() + "]";
            } else {
                band = "[" + currentLevel.getPrice().toPlainString() + " ; верх сетки]";
            }
            String msg = String.format(
                "Bot id=%d %s: mid=%s полоса %s → лимитный BUY по %s (см. файл лога «Creating BUY»).",
                bot.getId(), shortToken(outcomeTokenId), Double.toString(midPrice), band,
                currentLevel.getPrice().toPlainString());
            log.info(msg);
            NotificationModule.appendStatusInfo(msg);
        }
        handleBuySellOrdersForToken(outcomeTokenId, currentLevel, midPrice);
    }

    private void handleBuySellOrdersForToken(String outcomeTokenId, GridLevelModule currentLevel, double midPrice)
        throws Exception {
        if (currentLevel == null || currentLevel.getPrice() == null) {
            return;
        }
        checkAndCreateSellOrdersForFilledBuys(outcomeTokenId);

        var buyOrder = orderService.getNonPairedBuyOrder(bot.getId(), currentLevel.getPrice().doubleValue());

        if (buyOrder.isEmpty()) {
            var activeBuyOrder = orderService.getOrder(bot.getId(), outcomeTokenId,
                OrderSide.BUY, currentLevel.getPrice().doubleValue());
            if (activeBuyOrder.isPresent()) {
                return;
            }

            var activeSellWithGridBuyPrice = orderService.getActiveOrdersForBot(bot.getId()).stream()
                .filter(o -> o.getSide() == OrderSide.SELL
                    && o.getGridBuyPrice() != null
                    && outcomeTokenId.equalsIgnoreCase(o.getSymbol())
                    && Math.abs(o.getGridBuyPrice() - currentLevel.getPrice().doubleValue()) < 0.001)
                .findFirst();

            if (activeSellWithGridBuyPrice.isPresent()) {
                return;
            }

            if (currentLevel.getOrderAmount() != null && currentLevel.getPrice() != null) {
                Symbol symbol = PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
                var existingOrders = orderService.getActiveOrdersForBot(bot.getId()).stream()
                    .filter(o -> o.getSide() == OrderSide.BUY
                        && outcomeTokenId.equalsIgnoreCase(o.getSymbol())
                        && Math.abs(o.getGridPrice() - currentLevel.getPrice().doubleValue()) < 0.001)
                    .toList();

                if (existingOrders.isEmpty()) {
                    double inv = bot.getInvestmentSum() != null ? bot.getInvestmentSum() : 0.0;
                    BigDecimal investBd = BigDecimal.valueOf(inv);
                    BigDecimal reservedBd = BigDecimal.valueOf(orderService.sumOpenBuyReservedQuote(bot.getId()));
                    BigDecimal remaining = investBd.subtract(reservedBd).max(BigDecimal.ZERO);
                    BigDecimal half = currentLevel.getOrderAmount()
                        .divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_DOWN);
                    double minNotional = symbol.getNotionalFilter().getMinNotional();
                    BigDecimal minN = BigDecimal.valueOf(minNotional);
                    BigDecimal fromBudget = remaining.divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_DOWN);
                    // CLOB требует min notional на каждый ордер; половина «$1 на уровень» (0.5$ на ногу) иначе не проходит.
                    BigDecimal legQuote = half.max(minN).min(fromBudget);
                    if (legQuote.compareTo(minN) < 0) {
                        log.info(
                            "Bot {}: нет BUY на {} — на ногу остаётся {} USDC при min notional {} (половина уровня {} USDC, invest−open≈{}). "
                                + "Пополните баланс или увеличьте инвестиции на уровень.",
                            bot.getId(), outcomeTokenId, legQuote.toPlainString(), minNotional, half.toPlainString(),
                            remaining.toPlainString());
                        return;
                    }
                    if (half.compareTo(minN) < 0) {
                        log.info("Bot {}: BUY {} — размер ноги поднят с {} до {} USDC (min notional CLOB)",
                            bot.getId(), outcomeTokenId, half.toPlainString(), legQuote.toPlainString());
                    }
                    double limitPx = currentLevel.getPrice().doubleValue();
                    if (limitPx <= 0) {
                        return;
                    }
                    double rawQty = legQuote.divide(BigDecimal.valueOf(limitPx), 12, RoundingMode.HALF_DOWN)
                        .doubleValue();
                    double qty = TradingUtilsModule.adjustOrderQuantity(symbol, rawQty).doubleValue();
                    BigDecimal quoteBd = BigDecimal.valueOf(qty).multiply(BigDecimal.valueOf(limitPx));
                    BigDecimal minQuoteBd = BigDecimal.valueOf(minNotional);
                    // Округление qty к шагу лота (floor) даёт notional чуть < $1 — добираем до минимума шагами лота.
                    if (quoteBd.compareTo(minQuoteBd) < 0) {
                        double step = symbol.getLotSizeFilter().getStepSize();
                        BigDecimal stepBd = BigDecimal.valueOf(step);
                        BigDecimal minShares = minQuoteBd.divide(BigDecimal.valueOf(limitPx), 12, RoundingMode.UP)
                            .divide(stepBd, 0, RoundingMode.UP)
                            .multiply(stepBd);
                        double qtyUp = TradingUtilsModule.adjustOrderQuantity(symbol, minShares.doubleValue())
                            .doubleValue();
                        BigDecimal needQuote = BigDecimal.valueOf(qtyUp).multiply(BigDecimal.valueOf(limitPx));
                        if (needQuote.compareTo(fromBudget) > 0) {
                            String msg = String.format(
                                "Bot id=%d: BUY не создан — для min notional нужно ~%s USDC на ногу, доступно из бюджета %s (limit %.4f).",
                                bot.getId(), needQuote.toPlainString(), fromBudget.toPlainString(), limitPx);
                            log.info(msg);
                            NotificationModule.appendStatusInfo(msg);
                            return;
                        }
                        qty = qtyUp;
                        quoteBd = needQuote;
                    }
                    double quoteApprox = quoteBd.doubleValue();
                    if (quoteBd.compareTo(minQuoteBd) < 0) {
                        String msg = String.format(
                            "Bot id=%d: BUY не создан — notional %.4f < min %.2f после подгонки qty (limit %.4f).",
                            bot.getId(), quoteApprox, minNotional, limitPx);
                        log.info(msg);
                        NotificationModule.appendStatusInfo(msg);
                        return;
                    }
                    if (qty <= 0) {
                        return;
                    }
                    if (orderService.isOrderOpened(bot.getId(), outcomeTokenId, OrderSide.BUY, limitPx)) {
                        long t = System.currentTimeMillis();
                        if (t - lastSkipDueOpenOrderLogMs >= SKIP_OPEN_ORDER_LOG_INTERVAL_MS) {
                            lastSkipDueOpenOrderLogMs = t;
                            String msg = String.format(
                                "Bot id=%d: BUY на %s по %.4f не отправлен — такой ордер уже в локальном списке открытых.",
                                bot.getId(), shortToken(outcomeTokenId), limitPx);
                            log.info(msg);
                            NotificationModule.appendStatusInfo(msg);
                        }
                        return;
                    }
                    log.info("Creating BUY on token {} — quote ~{} USDC, size {} at limit {} (mid {}, invest−open≈{})",
                        outcomeTokenId, String.format("%.4f", quoteApprox), qty, limitPx, midPrice,
                        remaining.toPlainString());
                    createOrder(outcomeTokenId, limitPx, qty, OrderSide.BUY, null);
                }
            }
        }
    }

    private void checkAndCreateSellOrdersForFilledBuys(String defaultTokenHint) throws Exception {
        var filledBuyOrders = orderService.findUnParentedFilledBuyOrdersByBotId(bot.getId());
        if (filledBuyOrders == null || filledBuyOrders.isEmpty()) {
            return;
        }

        for (var buyOrder : filledBuyOrders) {
            if (processedBuyOrders.contains(buyOrder.getId())) {
                continue;
            }
            String legToken = buyOrder.getSymbol() != null && !buyOrder.getSymbol().isBlank()
                ? buyOrder.getSymbol() : defaultTokenHint;

            var existingSellForThisBuy = orderService.getActiveOrdersForBot(bot.getId()).stream()
                .filter(o -> o.getSide() == OrderSide.SELL
                    && o.getLinkedBuyOrderId() != null
                    && o.getLinkedBuyOrderId().equals(buyOrder.getId()))
                .findFirst();
            if (existingSellForThisBuy.isPresent()) {
                processedBuyOrders.add(buyOrder.getId());
                continue;
            }

            if (failedSellOrderCreations.contains(buyOrder.getId())) {
                processedBuyOrders.add(buyOrder.getId());
                continue;
            }

            double sellQuantity = calculateSellQuantityWithCommissions(buyOrder);
            double sellPrice = calculateNextGridPrice(buyOrder.getGridPrice());

            if (sellQuantity > 0) {
                try {
                    Symbol symbol = PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
                    var lotSizeFilter = symbol.getLotSizeFilter();
                    var notionalFilter = symbol.getNotionalFilter();

                    if (sellQuantity < lotSizeFilter.getMinQty()) {
                        processedBuyOrders.add(buyOrder.getId());
                        continue;
                    }

                    var orderValue = sellQuantity * sellPrice;
                    if (orderValue < notionalFilter.getMinNotional()) {
                        processedBuyOrders.add(buyOrder.getId());
                        continue;
                    }

                    createLinkedSellOrder(legToken, sellPrice, sellQuantity, buyOrder.getId(), buyOrder.getGridPrice());
                    processedBuyOrders.add(buyOrder.getId());
                    Platform.runLater(() -> orderObservable.onNext(new EventsModule.BotOrdersUpdatedEvent(bot)));

                } catch (Exception e) {
                    log.error("Bot {}: Error creating SELL for BUY {}: {}", bot.getId(), buyOrder.getId(), e.getMessage());
                    failedSellOrderCreations.add(buyOrder.getId());
                    processedBuyOrders.add(buyOrder.getId());
                }
            } else {
                processedBuyOrders.add(buyOrder.getId());
            }
        }
    }

    private double calculateNextGridPrice(double buyPrice) {
        int currentLevelIndex = -1;
        for (int i = 0; i < gridLevels.size(); i++) {
            if (Math.abs(gridLevels.get(i).price.doubleValue() - buyPrice) < 0.0001) {
                currentLevelIndex = i;
                break;
            }
        }

        if (currentLevelIndex >= 0 && currentLevelIndex < gridLevels.size() - 1) {
            return gridLevels.get(currentLevelIndex + 1).price.doubleValue();
        }

        if (currentLevelIndex == gridLevels.size() - 1 && gridLevels.size() >= 2) {
            double prevStep = gridLevels.get(gridLevels.size() - 1).price.doubleValue()
                - gridLevels.get(gridLevels.size() - 2).price.doubleValue();
            return buyPrice + prevStep * appConfigurationService.getGridMultiplier();
        }

        double multiplier = appConfigurationService.getGridMultiplier();
        return buyPrice * (1 + (multiplier - 1));
    }

    private double calculateSellQuantityWithCommissions(OrderDb buyOrder) {
        try {
            var tradeRepository = new modules.TradeRepositoryModule(gridBotRepository.getSessionFactory());
            var trades = tradeRepository.findByOrderId(buyOrder.getId());
            if (trades.isEmpty()) {
                return buyOrder.getExecutedQty() * 0.998;
            }
            BigDecimal totalBaseQuantity = BigDecimal.ZERO;
            BigDecimal totalCommissionInBase = BigDecimal.ZERO;
            for (var trade : trades) {
                var tradeQty = getDecimal(trade.getQty());
                totalBaseQuantity = totalBaseQuantity.add(tradeQty);
                if (trade.getCommissionAsset() != null && trade.getCommissionAsset().equals(bot.getAsset())) {
                    totalCommissionInBase = totalCommissionInBase.add(getDecimal(trade.getCommission()));
                } else if (trade.getConvertedCommissionAsset() != null
                    && trade.getConvertedCommissionAsset().equals(bot.getAsset())) {
                    totalCommissionInBase = totalCommissionInBase.add(getDecimal(trade.getConvertedCommission()));
                }
            }
            BigDecimal netQuantity = totalBaseQuantity.subtract(totalCommissionInBase);
            return netQuantity.multiply(getDecimal(0.999)).doubleValue();
        } catch (Exception e) {
            return buyOrder.getExecutedQty() * 0.998;
        }
    }

    private void createLinkedSellOrder(String outcomeTokenId, double price, double quantity, Long linkedBuyOrderId, Double gridBuyPrice)
        throws Exception {
        orderService.createLinkedOrder(bot, outcomeTokenId, OrderSide.SELL, OrderType.LIMIT, price, quantity,
            price, gridBuyPrice, linkedBuyOrderId);
    }

    private void createOrder(String outcomeTokenId, double price, double quantity, OrderSide side, Double gridBuyPrice)
        throws Exception {
        if (!orderService.isOrderOpened(bot.getId(), outcomeTokenId, side, price)) {
            orderService.createOrder(bot, outcomeTokenId, side, OrderType.LIMIT, price, quantity, price, gridBuyPrice);
        }
    }

    private Disposable subscribeOnOrderEvents() {
        return orderService.getOrderObservable()
            .observeOn(Schedulers.io())
            .filter(o -> o.getOrder().getGridBot().getId().equals(bot.getId()))
            .doOnError(e -> NotificationModule.handleError(e.getMessage(), false))
            .subscribe(e -> {
                try {
                    var o = e.getOrder();
                    if (o.getStatus().equals(OrderStatus.FILLED)
                        || o.getStatus().equals(OrderStatus.CANCELED)) {
                        log.info("Bot {} order event {} id {} {}", o.getGridBot().getId(), e.getType().name(),
                            o.getId(), o.getStatus().name());
                    }
                    gridBotRepository.refreshGridBot(bot);
                    orderObservable.onNext(new EventsModule.BotOrdersUpdatedEvent(bot));
                } catch (Exception ex) {
                    log.error("GridBotWorker subscription error bot {}: {}", bot.getId(), ex.getMessage());
                }
            });
    }

    public SimpleDoubleProperty getCurrentAssetPriceProperty() {
        return currentAssetPrice;
    }

    public double getTotalInvestment() {
        return gridLevels.stream()
            .map(level -> level.orderAmount.doubleValue())
            .mapToDouble(Double::doubleValue)
            .sum();
    }

    public void setInterval(int intervalInMs) {
        this.intervalInMs = intervalInMs;
        if (future != null && !future.isCancelled()) {
            stop();
            start();
        }
    }
}
