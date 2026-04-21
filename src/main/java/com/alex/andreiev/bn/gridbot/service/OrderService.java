package com.alex.andreiev.bn.gridbot.service;

import com.alex.andreiev.bn.gridbot.polymarket.PolymarketBridgeProcess;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketJsonOrders;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSession;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import modules.BinanceExceptionModule;
import modules.BinanceExceptionModule.IncorrectOrderSideException;
import modules.BinanceExceptionModule.QuantityTooSmallException;
import modules.CommonUtilsModule;
import modules.EventsModule;
import modules.ModelMapperModule;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.NotificationModule;
import modules.OrderRepositoryModule;
import modules.SymbolModule.Symbol;
import modules.TradingUtilsModule;
import modules.TradeModule.Order;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;
import io.reactivex.rxjava3.subjects.PublishSubject;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.mapstruct.factory.Mappers;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Log4j2
public class OrderService {
    private final PolymarketSession session;
    private final OrderRepositoryModule orderRepository;
    private final Map<Long, List<OrderDb>> openedOrders;
    private final ExecutorService executorService = Executors.newSingleThreadScheduledExecutor();
    private static final ObjectMapper JSON = new ObjectMapper();

    @Getter
    private final PublishSubject<EventsModule.OrderEvent> orderObservable = PublishSubject.create();
    private final ModelMapperModule mapper = Mappers.getMapper(ModelMapperModule.class);
    private boolean wasDisconnected = false;

    public OrderService(PolymarketSession session, OrderRepositoryModule orderRepository, int workerTimeout) {
        this.session = session;
        this.orderRepository = orderRepository;
        this.openedOrders = orderRepository.findActiveOrders().stream()
            .collect(Collectors.groupingBy(
                o -> o.getGridBot().getId(),
                Collectors.toCollection(CopyOnWriteArrayList::new)));
        ((ScheduledExecutorService) executorService).scheduleWithFixedDelay(this::doWork,
            1000, workerTimeout, TimeUnit.MILLISECONDS);
    }

    private void doWork() {
        try {
            checkForClosedOrders();
            if (wasDisconnected) {
                log.info("Order service - connection restored, continuing work");
                NotificationModule.handleInfo("Order service - connection restored, continuing work");
                wasDisconnected = false;
            }
        } catch (Exception e) {
            wasDisconnected = true;
            log.warn("Order service connection error, retrying: {}", e.getMessage());
            NotificationModule.handleWarning("Order service connection error, retrying: " + e.getMessage(), false);
        }
    }

    private Symbol symbolFor(GridBotDb bot) {
        if (!bot.isPolymarket()) {
            throw new IllegalStateException("Bot is not a Polymarket bot");
        }
        return PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
    }

    private record PostedOrder(Order order, String clobOrderId) {}

    /** USDC collateral на funder по данным CLOB {@code /balance-allowance}. */
    public record CollateralBalanceUsdc(double balanceUsdc, double allowanceUsdc) {}

    /**
     * Баланс и allowance USDC (COLLATERAL) для текущей сессии — те же величины, что использует postLimit.
     */
    public CollateralBalanceUsdc fetchCollateralBalanceUsdc() throws Exception {
        if (!session.isReady()) {
            throw new IOException("Polymarket session is not ready");
        }
        ObjectNode req = JSON.createObjectNode();
        req.put("action", "balanceAllowance");
        req.put("host", session.getClobHost());
        req.put("chainId", session.getChainId());
        req.put("privateKey", session.getPrivateKey());
        req.put("funderAddress", session.getFunderAddress());
        req.put("signatureType", session.getSignatureType());
        req.set("creds", JSON.valueToTree(session.getCreds()));
        req.put("assetType", "COLLATERAL");
        JsonNode root = PolymarketBridgeProcess.run(req);
        double bal = parseClobCollateralAmount(root.path("balance").asText("0"));
        double all = parseClobCollateralAmount(root.path("allowance").asText("0"));
        return new CollateralBalanceUsdc(bal, all);
    }

    /** CLOB отдаёт целое в 1e6 USDC или реже строку с десятичной точкой. */
    private static double parseClobCollateralAmount(String s) {
        if (s == null || s.isBlank()) {
            return 0.0;
        }
        String t = s.trim().replace(',', '.');
        if (t.indexOf('.') >= 0) {
            return Double.parseDouble(t);
        }
        try {
            return new BigDecimal(t).divide(new BigDecimal("1000000"), 8, RoundingMode.HALF_UP).doubleValue();
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static boolean isInsufficientPolymarketBalance(String message) {
        if (message == null) {
            return false;
        }
        String m = message.toLowerCase();
        return m.contains("balance") || m.contains("allowance") || m.contains("not enough");
    }

    /** CLOB: «balance: N, order amount: M» — N и M обычно в микро‑USDC (1 USDC = 1_000_000). */
    private static final Pattern POLY_BALANCE_AND_ORDER_MICRO =
        Pattern.compile("(?i)balance:\\s*(\\d+)\\s*,\\s*order amount:\\s*(\\d+)");

    private static String formatPolymarketMicroUsdcHint(String apiError) {
        if (apiError == null) {
            return null;
        }
        Matcher matcher = POLY_BALANCE_AND_ORDER_MICRO.matcher(apiError);
        if (!matcher.find()) {
            return null;
        }
        try {
            long balMicro = Long.parseLong(matcher.group(1));
            long orderMicro = Long.parseLong(matcher.group(2));
            return String.format(Locale.US,
                " — в USDC (API ÷ 1e6): на funder ≈ %.4f USDC, под этот ордер ≈ %.4f USDC.",
                balMicro / 1_000_000.0, orderMicro / 1_000_000.0);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Если CLOB пишет balance: 0 — сайт мог бы показать другой адрес (proxy), чем funder в приложении. */
    private static void appendPolymarketFunderHintIfReportedBalanceZero(StringBuilder msg, String apiError) {
        Matcher matcher = POLY_BALANCE_AND_ORDER_MICRO.matcher(apiError);
        if (!matcher.find()) {
            return;
        }
        try {
            if (Long.parseLong(matcher.group(1)) != 0) {
                return;
            }
        } catch (NumberFormatException e) {
            return;
        }
        msg.append(
            " Если на polymarket.com видите USDC, а здесь 0 — в настройках приложения в поле funder должен быть тот же адрес,"
                + " на котором в сети Polygon лежит USDC для CLOB (часто proxy/Safe из polymarket.com/settings, а не другой EOA)."
                + " Проверьте баланс USDC на Polygonscan именно для этого адреса.");
    }

    /** Минимальный размер (shares) по lot и min notional для Polymarket CLOB. */
    private static double minViableOutcomeSize(Symbol symbol, double price) {
        double minQty = symbol.getLotSizeFilter().getMinQty();
        double minNotional = symbol.getNotionalFilter().getMinNotional();
        double fromNotional = minNotional / Math.max(price, 1e-12);
        double raw = Math.max(minQty, fromNotional);
        return TradingUtilsModule.adjustOrderQuantity(symbol, raw).doubleValue();
    }

    private PostedOrder postLimitSingleAttempt(GridBotDb bot, String tokenId, OrderSide side, double price, double size)
        throws IOException, InterruptedException {
        ObjectNode req = JSON.createObjectNode();
        req.put("action", "postLimit");
        req.put("host", session.getClobHost());
        req.put("chainId", session.getChainId());
        req.put("privateKey", session.getPrivateKey());
        req.put("funderAddress", session.getFunderAddress());
        req.put("signatureType", session.getSignatureType());
        req.set("creds", JSON.valueToTree(session.getCreds()));
        req.put("tokenId", tokenId);
        req.put("side", side.name());
        req.put("price", price);
        req.put("size", size);
        req.put("tickSize", bot.getClobTickSize());
        req.put("negRisk", bot.getClobNegRisk() != null && bot.getClobNegRisk());

        JsonNode root = PolymarketBridgeProcess.run(req);
        JsonNode resp = root.path("response");
        if (resp.isObject() && resp.hasNonNull("error")) {
            String err = resp.get("error").asText();
            int st = resp.path("status").asInt(0);
            StringBuilder msg = new StringBuilder("Polymarket postLimit: ").append(err);
            if (st != 0) {
                msg.append(" (HTTP ").append(st).append(")");
            }
            String el = err.toLowerCase();
            if (el.contains("invalid signature")) {
                msg.append(
                    ". Если funder совпадает с адресом кошелька от ключа — в настройках выберите тип подписи «0 — EOA».");
            } else if (el.contains("balance") || el.contains("allowance")) {
                String microHint = formatPolymarketMicroUsdcHint(err);
                if (microHint != null) {
                    msg.append(microHint);
                }
                appendPolymarketFunderHintIfReportedBalanceZero(msg, err);
                msg.append(
                    " На адресе funder в сети Polygon нужен USDC под ордера CLOB (баланс/allowance). Пополните этот адрес через Polymarket или переводом USDC в Polygon.");
            }
            throw new IOException(msg.toString());
        }
        String oid = PolymarketJsonOrders.extractClobOrderId(root);
        if (oid == null || oid.isBlank()) {
            oid = PolymarketJsonOrders.extractClobOrderId(resp);
        }
        if (oid == null || oid.isBlank()) {
            throw new IOException("Polymarket postLimit: missing order id in " + root);
        }

        ObjectNode getReq = JSON.createObjectNode();
        getReq.put("action", "getOrder");
        getReq.put("host", session.getClobHost());
        getReq.put("chainId", session.getChainId());
        getReq.put("privateKey", session.getPrivateKey());
        getReq.put("funderAddress", session.getFunderAddress());
        getReq.put("signatureType", session.getSignatureType());
        getReq.set("creds", JSON.valueToTree(session.getCreds()));
        getReq.put("orderId", oid);
        JsonNode got = PolymarketBridgeProcess.run(getReq);
        JsonNode orderJson = got.path("order");
        if (orderJson.isMissingNode() || orderJson.isNull()) {
            orderJson = resp;
        }
        Order ord = PolymarketJsonOrders.fromClobOrderJson(orderJson, tokenId);
        return new PostedOrder(ord, oid);
    }

    /**
     * BUY: при «not enough balance» уменьшает размер (деление пополам до мин. лота / notional), чтобы можно было
     * выставить хотя бы один ордер при нехватке средств на весь грид. SELL — без уменьшения.
     */
    private PostedOrder postLimitAndFetch(GridBotDb bot, String tokenId, OrderSide side, double price, double size)
        throws Exception {
        Symbol symbol = symbolFor(bot);
        double initial = TradingUtilsModule.adjustOrderQuantity(symbol, size).doubleValue();
        IOException lastIo = null;
        double trySize = initial;
        final int maxAttempts = side == OrderSide.BUY ? 22 : 1;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            double q;
            try {
                q = TradingUtilsModule.adjustOrderQuantity(symbol, trySize).doubleValue();
            } catch (QuantityTooSmallException e) {
                if (lastIo != null) {
                    throw lastIo;
                }
                throw new IOException(
                    "Polymarket postLimit: недостаточно баланса под минимальный размер ордера (после уменьшения размера).",
                    e);
            }
            try {
                PostedOrder posted = postLimitSingleAttempt(bot, tokenId, side, price, q);
                if (attempt > 0 && side == OrderSide.BUY) {
                    log.info("Polymarket BUY: размер уменьшен с {} до {} (недостаточно баланса на полный грид)",
                        initial, q);
                }
                return posted;
            } catch (IOException e) {
                lastIo = e;
                if (side != OrderSide.BUY || !isInsufficientPolymarketBalance(e.getMessage())) {
                    throw e;
                }
                double minViable = minViableOutcomeSize(symbol, price);
                if (q <= minViable + 1e-9) {
                    throw e;
                }
                trySize = Math.max(minViable, trySize / 2.0);
            }
        }
        if (lastIo != null) {
            throw lastIo;
        }
        throw new IOException("Polymarket postLimit: internal retry error");
    }

    public OrderDb createOrder(GridBotDb bot, String outcomeTokenId, OrderSide orderSide, OrderType orderType,
                               double price, double quantity, double gridPrice,
                               Double gridBuyPrice) throws Exception {
        var symbol = symbolFor(bot);
        checkOrderIsOpened(bot.getId(), outcomeTokenId, orderSide, gridPrice);
        var decimalPrice = TradingUtilsModule.adjustOrderPrice(symbol, price);
        var decimalQty = TradingUtilsModule.adjustOrderQuantity(symbol, quantity);

        if (orderSide != OrderSide.BUY && orderSide != OrderSide.SELL) {
            throw new IncorrectOrderSideException("During order creation.", orderSide);
        }

        var posted = postLimitAndFetch(bot, outcomeTokenId, orderSide, decimalPrice.doubleValue(),
            decimalQty.doubleValue());
        log.info("Polymarket order created: {}", posted.order());

        var dbOrder = mapper.convertBnOrderToDBOrder(posted.order());
        dbOrder.setClobOrderId(posted.clobOrderId());
        dbOrder.setGridPrice(gridPrice);
        dbOrder.setGridBuyPrice(gridBuyPrice);
        dbOrder.setGridBot(bot);

        Integer generation = bot.getCurrentGeneration();
        if (generation == null) {
            generation = 1;
            bot.setCurrentGeneration(1);
        }
        dbOrder.setOrderGeneration(generation);

        var existingOrder = orderRepository.findById(dbOrder.getId());
        if (existingOrder != null) {
            log.warn("Order with id {} already exists, skipping save", dbOrder.getId());
            dbOrder = existingOrder;
        } else {
            var finalDbOrder = dbOrder;
            dbOrder = CommonUtilsModule.runWithRetry(() -> orderRepository.save(finalDbOrder), "Saving order");
        }

        var l = openedOrders.get(bot.getId());
        if (l == null) {
            openedOrders.put(bot.getId(), new CopyOnWriteArrayList<>(List.of(dbOrder)));
        } else {
            l.add(dbOrder);
        }

        if (dbOrder.getType().equals(OrderType.MARKET) || dbOrder.getStatus().equals(OrderStatus.FILLED)) {
            if (dbOrder.getSide().equals(OrderSide.SELL)) {
                setParentForSellOrder(dbOrder);
            }
            NotificationModule.notifyOrderStatusChanged(String.format("Bot id: %d, %s order. Symbol: %s",
                dbOrder.getGridBot().getId(), dbOrder.getSide().name(), dbOrder.getSymbol()),
                posted.order().getStatus().name(), dbOrder.getStatus().name());
            orderObservable.onNext(new EventsModule.OrderEvent(EventsModule.OrderEvent.EventType.ADDED, dbOrder));
            return dbOrder;
        }

        NotificationModule.notifyOrderCreated(String.format("Bot id: %d, %s order. Symbol: %s, price: %s, quantity: %s",
            dbOrder.getGridBot().getId(), dbOrder.getSide().name(), dbOrder.getSymbol(),
            dbOrder.getPrice(), dbOrder.getOrigQty()));
        orderObservable.onNext(new EventsModule.OrderEvent(EventsModule.OrderEvent.EventType.ADDED, dbOrder));
        return dbOrder;
    }

    public OrderDb createLinkedOrder(GridBotDb bot, String outcomeTokenId, OrderSide orderSide, OrderType orderType,
                                     double price, double quantity, double gridPrice,
                                     Double gridBuyPrice, Long linkedBuyOrderId) throws Exception {
        var symbol = symbolFor(bot);
        checkOrderIsOpened(bot.getId(), outcomeTokenId, orderSide, gridPrice);
        var decimalPrice = TradingUtilsModule.adjustOrderPrice(symbol, price);
        var decimalQty = TradingUtilsModule.adjustOrderQuantity(symbol, quantity);

        if (orderSide != OrderSide.BUY && orderSide != OrderSide.SELL) {
            throw new IncorrectOrderSideException("During linked order creation.", orderSide);
        }

        var posted = postLimitAndFetch(bot, outcomeTokenId, orderSide, decimalPrice.doubleValue(),
            decimalQty.doubleValue());
        log.info("Polymarket linked order created: {}", posted.order());

        var dbOrder = mapper.convertBnOrderToDBOrder(posted.order());
        dbOrder.setClobOrderId(posted.clobOrderId());
        dbOrder.setGridPrice(gridPrice);
        dbOrder.setGridBuyPrice(gridBuyPrice);
        dbOrder.setGridBot(bot);
        dbOrder.setLinkedBuyOrderId(linkedBuyOrderId);

        Integer generation = bot.getCurrentGeneration();
        if (generation == null) {
            generation = 1;
            bot.setCurrentGeneration(1);
        }
        dbOrder.setOrderGeneration(generation);

        var existingOrder = orderRepository.findById(dbOrder.getId());
        if (existingOrder != null) {
            log.warn("Linked order with id {} already exists, skipping save", dbOrder.getId());
            dbOrder = existingOrder;
        } else {
            var finalDbOrder = dbOrder;
            dbOrder = CommonUtilsModule.runWithRetry(() -> orderRepository.save(finalDbOrder), "Saving linked order");
        }

        var l = openedOrders.get(bot.getId());
        if (l == null) {
            openedOrders.put(bot.getId(), new CopyOnWriteArrayList<>(List.of(dbOrder)));
        } else {
            l.add(dbOrder);
        }

        if (dbOrder.getType().equals(OrderType.MARKET) || dbOrder.getStatus().equals(OrderStatus.FILLED)) {
            if (dbOrder.getSide().equals(OrderSide.SELL)) {
                setParentForLinkedSellOrder(dbOrder);
            }
            NotificationModule.notifyOrderStatusChanged(String.format("Bot id: %d, %s order. Symbol: %s",
                dbOrder.getGridBot().getId(), dbOrder.getSide().name(), dbOrder.getSymbol()),
                posted.order().getStatus().name(), dbOrder.getStatus().name());
            orderObservable.onNext(new EventsModule.OrderEvent(EventsModule.OrderEvent.EventType.ADDED, dbOrder));
            return dbOrder;
        }

        NotificationModule.notifyOrderCreated(String.format("Bot id: %d, %s order. Symbol: %s, price: %s, quantity: %s",
            dbOrder.getGridBot().getId(), dbOrder.getSide().name(), dbOrder.getSymbol(),
            dbOrder.getPrice(), dbOrder.getOrigQty()));
        orderObservable.onNext(new EventsModule.OrderEvent(EventsModule.OrderEvent.EventType.ADDED, dbOrder));
        return dbOrder;
    }

    public List<OrderDb> getActiveOrdersForBot(long botId) {
        return openedOrders.getOrDefault(botId, List.of());
    }

    /**
     * Суммарный номинал открытых BUY (цена × неисполненный объём) — чтобы не превысить лимит инвестиций бота
     * при многих уровнях сетки.
     */
    public double sumOpenBuyReservedQuote(long botId) {
        return getActiveOrdersForBot(botId).stream()
            .filter(o -> o.getSide() == OrderSide.BUY)
            .filter(o -> o.getStatus() == OrderStatus.NEW || o.getStatus() == OrderStatus.PARTIALLY_FILLED)
            .mapToDouble(o -> {
                double p = o.getPrice() != null ? o.getPrice() : 0.0;
                double orig = o.getOrigQty() != null ? o.getOrigQty() : 0.0;
                double ex = o.getExecutedQty() != null ? o.getExecutedQty() : 0.0;
                double openQty = Math.max(0.0, orig - ex);
                return p * openQty;
            })
            .sum();
    }

    public Optional<OrderDb> getNonPairedBuyOrder(long botId, double gridPrice) throws InterruptedException {
        return CommonUtilsModule.runWithRetry(() -> orderRepository.getNonPairedBuyOrder(botId, gridPrice),
            "getNonPairedBuyOrder");
    }

    public void setParentForSellOrder(OrderDb unpairedBuyOrder, OrderDb sellOrder) throws InterruptedException {
        log.info("Set parent sell order. Bot id: {}, parent order id = {}, symbol: {}, childBotId = {}",
            sellOrder.getGridBot().getId(), sellOrder.getId(), sellOrder.getSymbol(), unpairedBuyOrder.getId());
        unpairedBuyOrder.setSellOrder(sellOrder);
        CommonUtilsModule.runWithRetry(() -> orderRepository.save(unpairedBuyOrder), "Saving order");
    }

    public Optional<OrderDb> getOrderBySellOrder(OrderDb sellOrder) throws InterruptedException {
        return CommonUtilsModule.runWithRetry(() -> orderRepository.getOrderBySellOrder(sellOrder),
            "getOrderBySellOrder");
    }

    public void setParentForSellOrder(OrderDb parentSellOrderDb) throws InterruptedException {
        if (parentSellOrderDb.getLinkedBuyOrderId() != null) {
            var linkedBuyOrder = orderRepository.findById(parentSellOrderDb.getLinkedBuyOrderId());
            if (linkedBuyOrder != null && linkedBuyOrder.getSellOrder() == null) {
                setParentForSellOrder(linkedBuyOrder, parentSellOrderDb);
                return;
            }
        }
        var existingBuyOrder = getOrderBySellOrder(parentSellOrderDb);
        if (existingBuyOrder.isPresent()) {
            return;
        }
        if (parentSellOrderDb.getGridBuyPrice() != null) {
            var buyOrders = findUnParentedFilledBuyOrdersByBotId(parentSellOrderDb.getGridBot().getId());
            if (buyOrders != null && !buyOrders.isEmpty()) {
                var exactPriceBuy = buyOrders.stream()
                    .filter(buy -> Math.abs(buy.getGridPrice() - parentSellOrderDb.getGridBuyPrice()) < 0.001)
                    .min(Comparator.comparing(OrderDb::getTime));
                if (exactPriceBuy.isPresent()) {
                    setParentForSellOrder(exactPriceBuy.get(), parentSellOrderDb);
                    return;
                }
            }
        }
        var buyOrders = findUnParentedFilledBuyOrdersByBotId(parentSellOrderDb.getGridBot().getId());
        if (buyOrders == null || buyOrders.isEmpty()) {
            return;
        }
        var oldestBuy = buyOrders.stream().min(Comparator.comparing(OrderDb::getTime));
        oldestBuy.ifPresent(orderDb -> {
            try {
                setParentForSellOrder(orderDb, parentSellOrderDb);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    public void setParentForLinkedSellOrder(OrderDb sellOrder) throws InterruptedException {
        if (sellOrder.getLinkedBuyOrderId() == null) {
            return;
        }
        var buyOrder = orderRepository.findById(sellOrder.getLinkedBuyOrderId());
        if (buyOrder == null || buyOrder.getSellOrder() != null) {
            return;
        }
        buyOrder.setSellOrder(sellOrder);
        CommonUtilsModule.runWithRetry(() -> orderRepository.save(buyOrder), "Saving linked order");
    }

    public void checkOrderIsOpened(long botId, String outcomeTokenId, OrderSide orderSide, double gridPrice) {
        var order = getOrder(botId, outcomeTokenId, orderSide, gridPrice);
        if (order.isPresent()) {
            throw new BinanceExceptionModule.OrderAlreadyExistsException(order.get());
        }
    }

    public boolean isOrderOpened(long botId, String outcomeTokenId, OrderSide orderSide, double gridPrice) {
        return getOrder(botId, outcomeTokenId, orderSide, gridPrice).isPresent();
    }

    public Optional<OrderDb> getOrder(long botId, String outcomeTokenId, OrderSide orderSide, double gridPrice) {
        return openedOrders.getOrDefault(botId, List.of()).stream()
            .filter(o -> o.getSymbol().equalsIgnoreCase(outcomeTokenId)
                && o.getSide().equals(orderSide) && Math.abs(o.getGridPrice() - gridPrice) < 1e-9)
            .findFirst();
    }

    private void checkForClosedOrders() throws Exception {
        ObjectNode openReq = JSON.createObjectNode();
        openReq.put("action", "getOpenOrders");
        openReq.put("host", session.getClobHost());
        openReq.put("chainId", session.getChainId());
        openReq.put("privateKey", session.getPrivateKey());
        openReq.put("funderAddress", session.getFunderAddress());
        openReq.put("signatureType", session.getSignatureType());
        openReq.set("creds", JSON.valueToTree(session.getCreds()));
        openReq.set("params", JSON.createObjectNode());
        JsonNode openRoot = PolymarketBridgeProcess.run(openReq);
        Set<String> openIds = new HashSet<>();
        for (JsonNode o : openRoot.withArray("orders")) {
            String id = o.path("id").asText("");
            if (id.isBlank()) {
                id = o.path("orderID").asText("");
            }
            if (!id.isBlank()) {
                openIds.add(id);
            }
        }

        for (var orderList : openedOrders.values()) {
            if (orderList.isEmpty()) {
                continue;
            }
            for (var o : new ArrayList<>(orderList)) {
                String cid = o.getClobOrderId();
                if (cid == null || cid.isBlank()) {
                    continue;
                }
                if (openIds.contains(cid)) {
                    continue;
                }
                ObjectNode getReq = JSON.createObjectNode();
                getReq.put("action", "getOrder");
                getReq.put("host", session.getClobHost());
                getReq.put("chainId", session.getChainId());
                getReq.put("privateKey", session.getPrivateKey());
                getReq.put("funderAddress", session.getFunderAddress());
                getReq.put("signatureType", session.getSignatureType());
                getReq.set("creds", JSON.valueToTree(session.getCreds()));
                getReq.put("orderId", cid);
                JsonNode got = PolymarketBridgeProcess.run(getReq);
                JsonNode orderJson = got.path("order");
                Order remote = PolymarketJsonOrders.fromClobOrderJson(orderJson, o.getSymbol());
                changeOrderStatus(o, remote);
            }
        }
    }

    private void changeOrderStatus(OrderDb orderDb, Order remote) throws InterruptedException {
        var oldStatus = orderDb.getStatus();
        var refreshedOrder = mapper.convertBnOrderToDBOrder(remote);
        refreshedOrder.setClobOrderId(orderDb.getClobOrderId());
        refreshedOrder.setGridBot(orderDb.getGridBot());
        refreshedOrder.setGridPrice(orderDb.getGridPrice());
        refreshedOrder.setGridBuyPrice(orderDb.getGridBuyPrice());
        refreshedOrder.setSellOrder(orderDb.getSellOrder());

        var finalRefreshedOrder = refreshedOrder;
        refreshedOrder = CommonUtilsModule.runWithRetry(() -> orderRepository.save(finalRefreshedOrder), "Saving order");

        if (refreshedOrder.getSide().equals(OrderSide.SELL)
            && (refreshedOrder.getStatus().equals(OrderStatus.FILLED)
            || refreshedOrder.getStatus().equals(OrderStatus.PARTIALLY_FILLED))) {
            setParentForSellOrder(refreshedOrder);
        }

        if (remote.getStatus() != OrderStatus.PARTIALLY_FILLED) {
            var orderList = openedOrders.get(orderDb.getGridBot().getId());
            if (orderList != null) {
                orderList.remove(orderDb);
            }
        } else {
            orderDb.merge(refreshedOrder);
        }

        if (!oldStatus.equals(refreshedOrder.getStatus())
            && (refreshedOrder.getStatus().equals(OrderStatus.FILLED)
            || refreshedOrder.getStatus().equals(OrderStatus.CANCELED))) {
            log.info("Order {} status changed: {} -> {}", refreshedOrder.getId(), oldStatus, refreshedOrder.getStatus());
        }

        NotificationModule.notifyOrderStatusChanged(String.format("Bot id: %d, %s order. Symbol: %s",
            orderDb.getGridBot().getId(), orderDb.getSide().name(), orderDb.getSymbol()),
            oldStatus.name(), orderDb.getStatus().name());
        orderObservable.onNext(new EventsModule.OrderEvent(EventsModule.OrderEvent.EventType.UPDATED, refreshedOrder));
    }

    public Double getActiveSellsQty(long botId) {
        var val = orderRepository.getActiveSellsQty(botId);
        return val != null ? val : 0d;
    }

    public List<OrderDb> findUnParentedFilledBuyOrdersByBotId(long botId) throws InterruptedException {
        return CommonUtilsModule.runWithRetry(() -> orderRepository.findUnParentedFilledBuyOrdersByBotId(botId),
            "findUnParentedFilledBuyOrdersByBotId");
    }

    public void cancelOrder(OrderDb orderDb) throws Exception {
        if (orderDb.getClobOrderId() == null || orderDb.getClobOrderId().isBlank()) {
            throw new IllegalStateException("Order has no clobOrderId");
        }
        ObjectNode req = JSON.createObjectNode();
        req.put("action", "cancel");
        req.put("host", session.getClobHost());
        req.put("chainId", session.getChainId());
        req.put("privateKey", session.getPrivateKey());
        req.put("funderAddress", session.getFunderAddress());
        req.put("signatureType", session.getSignatureType());
        req.set("creds", JSON.valueToTree(session.getCreds()));
        ObjectNode payload = JSON.createObjectNode();
        payload.put("orderID", orderDb.getClobOrderId());
        req.set("payload", payload);
        PolymarketBridgeProcess.run(req);
        CommonUtilsModule.runWithRetry(() -> orderRepository.cancelOrder(orderDb), "Cancel order");
    }

    public void shutdown() {
        log.info("Shutdown Order Service");
        executorService.shutdownNow();
        orderObservable.onComplete();
    }
}
