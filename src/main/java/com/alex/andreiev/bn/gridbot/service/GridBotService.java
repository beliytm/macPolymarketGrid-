//src/main/java/com/alex/andreiev/bn/gridbot/service/GridBotService.java
package com.alex.andreiev.bn.gridbot.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.core.type.TypeReference;
import modules.NotificationModule;

import modules.AppConfigurationServiceModule;
import modules.EventsModule;
import modules.GridLevelModule;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderSide;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.GridProfitPair;
import modules.ModelDbModule.OrderDb;
import modules.ModelDbModule.TotalsDb;
import com.alex.andreiev.bn.gridbot.polymarket.ClobPublicClient;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import modules.GridBotRepositoryModule;
import modules.TotalsRepositoryModule;
import modules.CommonUtilsModule;
import static modules.MathUtilsModule.getDecimal;
import modules.TradingUtilsModule;
import com.alex.andreiev.bn.gridbot.worker.GridBotWorker;
import com.fasterxml.jackson.core.JsonProcessingException;

import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.subjects.PublishSubject;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class GridBotService {

   private final ClobPublicClient clobPublic;
   private final OrderService orderService;
   private final GridBotRepositoryModule gridBotRepository;
   private final TotalsRepositoryModule totalsRepository;
   private final AppConfigurationServiceModule appConfigurationService; // Додано нове поле
   private final Map<Long, GridBotDb> activeBotsMap;
   private final Map<Long, GridBotDb> disabledBotsMap;
   private final Map<Long, GridBotWorker> workersMap = new HashMap<>();
   private final int priceCheckTimeout;
   @Getter
   private final PublishSubject<EventsModule.BotOrdersUpdatedEvent> orderObservable = PublishSubject.create();
   private final HashMap<Long, Disposable> finalWorkerObservableDescriptors = new HashMap<>();

    public GridBotService(ClobPublicClient clobPublic, GridBotRepositoryModule gridBotRepository,
                        TotalsRepositoryModule totalsRepository, OrderService orderService,
                        AppConfigurationServiceModule appConfigurationService,
                        int priceCheckTimeout) {
       this.clobPublic = clobPublic;
       this.gridBotRepository = gridBotRepository;
       this.totalsRepository = totalsRepository;
       this.orderService = orderService;
       this.appConfigurationService = appConfigurationService;
       this.priceCheckTimeout = priceCheckTimeout;

       activeBotsMap = gridBotRepository.findActiveBots().stream()
           .collect(Collectors.toMap(GridBotDb::getId, Function.identity()));
       disabledBotsMap = gridBotRepository.findDisabledBots().stream()
           .collect(Collectors.toMap(GridBotDb::getId, Function.identity()));
       startAllActiveBots();
   }

    private static Symbol symbolForGridBot(GridBotDb bot) {
        if (bot == null || bot.getClobTickSize() == null || bot.getClobTickSize().isBlank()) {
            return null;
        }
        return PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
    }

    private void startAllActiveBots() {
       for (var bot : activeBotsMap.values()) {
           try {
               Thread.sleep(600);
               startBotWorker(bot);
           } catch (InterruptedException e) {
               throw new RuntimeException(String.format("Wasn't able to run bot with id `%s` due to " +
                   "interrupted exception: %s", bot.getId(), e.getMessage()));
           }
       }
   }

    private void startBotWorker(GridBotDb gridBotDb) {
        try {
            // Проверка совместимости и обновление полей бота при необходимости
            ensureBotCompatibility(gridBotDb);
            
            // Додано appConfigurationService в конструктор
            var worker = new GridBotWorker(gridBotDb, clobPublic, orderService, gridBotRepository,
                appConfigurationService, priceCheckTimeout, true);
            finalWorkerObservableDescriptors.put(gridBotDb.getId(), subscribeOnOrderEvents(worker));
            workersMap.put(gridBotDb.getId(), worker);
            worker.start();
            NotificationModule.handleInfo(String.format("Bot with id = %d and pair = %s has been started",
                gridBotDb.getId(), gridBotDb.getTradingPair()));
        } catch (RuntimeException ex) {
            var msg = String.format("Error during starting bot worker for bot with id %d (%s)",
                gridBotDb.getId(), gridBotDb.getTradingPair());
            NotificationModule.handleError(msg, false);
        }
    }

    // Добавить новый метод для проверки совместимости бота
    private void ensureBotCompatibility(GridBotDb bot) {
        try {
            // Проверка и обновление необходимых полей для совместимости
            // Пример: Добавление значений по умолчанию для новых полей, если они отсутствуют
            
            // Если у бота нет структуры gridLevels, создаем её
            if (bot.getSerializedGridLevels() == null) {
                var levels = TradingUtilsModule.calculateGridLevels(
                    Boolean.TRUE.equals(bot.getLinearGrid()),
                    Boolean.TRUE.equals(bot.getUniformInvestment()),
                    bot.getStartPrice(),
                    bot.getEndPrice(),
                    bot.getGridsCount(),
                    bot.getInvestmentSum(),
                    appConfigurationService.getGridMultiplier(),
                    18.38,
                    symbolForGridBot(bot)
                );
                
                ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                bot.setSerializedGridLevels(mapper.writeValueAsString(levels));
                gridBotRepository.save(bot);
            }
        } catch (Exception e) {
            NotificationModule.handleWarning("Bot compatibility check failed: " + e.getMessage(), false);
        }
    }

   public void stopAllActiveBots() {
    for (var worker : workersMap.values()) {
        try {
            cancelOrderSubscription(worker.getBot().getId());
            worker.stop();
        } catch (RuntimeException ex) {
            var msg = String.format("Error during stopping bot worker for bot with id %d (%s)",
                worker.getBot().getId(), worker.getBot().getTradingPair());
            NotificationModule.handleError(msg, false);
        }
    }
    NotificationModule.handleInfo("All bots have been stopped");
}

public GridBotDb createPolymarketBot(PolymarketMarketRow market, Double startPrice, Double endPrice,
                                     Double investmentSum, Integer gridCount, boolean linearGrid,
                                     boolean uniformInvestment,
                                     Double geometricRatio, Double baseAmount) throws InterruptedException {
    var symbol = PolymarketSymbolFactory.forTickSize(market.getTickSize());
    var levels = TradingUtilsModule.calculateGridLevels(
        linearGrid,
        uniformInvestment,
        startPrice,
        endPrice,
        gridCount,
        investmentSum,
        geometricRatio,
        baseAmount,
        symbol
    );
    String serializedLevels;
    try {
        ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        serializedLevels = mapper.writeValueAsString(levels);
    } catch (JsonProcessingException e) {
        throw new RuntimeException("Failed to serialize grid levels: " + e.getMessage());
    }
    var bot = GridBotDb.builder()
        .asset(market.getSlug())
        .operationAsset("USDC")
        .clobYesTokenId(market.getYesTokenId())
        .clobNoTokenId(market.getNoTokenId())
        .clobTickSize(market.getTickSize())
        .clobNegRisk(market.isNegRisk())
        .linearGrid(linearGrid)
        .uniformInvestment(uniformInvestment)
        .startPrice(startPrice)
        .endPrice(endPrice)
        .investmentSum(investmentSum)
        .gridsCount(gridCount)
        .creationDate(Instant.now())
        .orders(new ArrayList<>())
        .serializedGridLevels(serializedLevels)
        .build();
    var finalBot = bot;
    bot = CommonUtilsModule.runWithRetry(() -> gridBotRepository.save(finalBot), "Saving bot");
    bot = gridBotRepository.save(bot);
    activeBotsMap.put(bot.getId(), bot);
    NotificationModule.handleInfo(String.format("Polymarket bot id=%d market=%s", bot.getId(), market.getSlug()));
    startBotWorker(bot);
    return bot;
}

public GridBotDb createBot(Symbol symbol, Double startPrice, Double endPrice,
                      Double investmentSum, Integer gridCount, boolean linearGrid,
                      boolean uniformInvestment,
                      Double geometricRatio, Double baseAmount) throws InterruptedException {
    var levels = TradingUtilsModule.calculateGridLevels(
        linearGrid,
        uniformInvestment,
        startPrice,
        endPrice,
        gridCount,
        investmentSum,
        geometricRatio,
        baseAmount,
        symbol
    );

    // Сериализуем уровни в JSON
    String serializedLevels;
    try {
        ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        serializedLevels = mapper.writeValueAsString(levels);
    } catch (JsonProcessingException e) {
        throw new RuntimeException("Failed to serialize grid levels: " + e.getMessage());
    }

    var bot = GridBotDb.builder()
        .asset(symbol.getBaseAsset())
        .operationAsset(symbol.getQuoteAsset())
        .startPrice(startPrice)
        .endPrice(endPrice)
        .investmentSum(investmentSum)
        .gridsCount(gridCount)
        .linearGrid(linearGrid)
        .uniformInvestment(uniformInvestment)
        .creationDate(Instant.now())
        .orders(new ArrayList<>())
        .serializedGridLevels(serializedLevels)  // Сохраняем сериализованные уровни
        .build();

    var finalBot = bot;
    bot = CommonUtilsModule.runWithRetry(() -> gridBotRepository.save(finalBot), "Saving bot");
    bot = gridBotRepository.save(bot);
    activeBotsMap.put(bot.getId(), bot);
    NotificationModule.handleInfo(String.format("Bot with id = %d and pair = %s has been created",
        bot.getId(), symbol.getSymbol()));
    startBotWorker(bot);
    return bot;
}

public GridBotDb stopBot(long botId) throws InterruptedException {
    if (!activeBotsMap.containsKey(botId)) {
        throw new RuntimeException(String.format("The bot with id = %d is not in the bot list.", botId));
    }
    if (!workersMap.containsKey(botId)) {
        throw new RuntimeException(String.format("The bot with id = %d is not in the worker list.", botId));
    }
    var worker = workersMap.get(botId);
       var bot = worker.getBot();
       worker.stop();
       try {
           var activeOrders = orderService.getActiveOrdersForBot(botId);

           var activeSellOrders = activeOrders.stream()
               .filter(o -> o.getSide() == OrderSide.SELL)
               .toList();

           if (!activeSellOrders.isEmpty()) {
               var ordersSum = activeSellOrders.stream()
                   .collect(Collectors.summarizingDouble(OrderDb::getOrigQty))
                   .getSum();
               NotificationModule.handleInfo(String.format("Disabling bot with id = %d. " +
                       "%s %s will be returned to the spot.",
                   botId, getDecimal(ordersSum), bot.getOperationAsset()));
           }

           for (var order : activeOrders) {
               try {
                   orderService.cancelOrder(order);
               } catch (Exception e) {
                   NotificationModule.handleError(String.format("Error during order deletion " +
                           "(id = %d, symbol = %s, quantity = %s)",
                       order.getId(), order.getSymbol(), getDecimal(order.getOrigQty())), false);
               }
           }
           NotificationModule.handleInfo(String.format("All open orders for bot (id = %d, symbol = %s) " +
               "have been canceled.", botId, worker.getBot().getTradingPair()));

           saveTotals(botId);
           gridBotRepository.refreshGridBot(bot);
           var finalBot = bot;
           bot = CommonUtilsModule.runWithRetry(() -> gridBotRepository.disableBot(finalBot), "Bot disabling");
           NotificationModule.handleInfo(String.format("Bot with id = %s has been stopped", botId));
           workersMap.remove(botId);
           activeBotsMap.remove(botId);
           disabledBotsMap.put(botId, bot);
           return bot;
       } catch (Exception e) {
           worker.start();
           throw e;
       }
   }

public void changeBotInvestmentSum(long botId, double sum) throws InterruptedException {
    var bot = getBotById(botId);
    if (bot == null) {
        throw new RuntimeException(String.format("Cannot find the bot with id = %d", botId));
    }

    if (bot.isDisabled != null && bot.isDisabled) {
        throw new RuntimeException(String.format("The bot with id = %d is stopped.", botId));
    }

    if (sum < 0) {
        throw new RuntimeException("Investment sum cannot be negative");
    }

    // Увеличиваем поколение ордеров
    Integer currentGen = bot.getCurrentGeneration();
    if (currentGen == null) {
        currentGen = 1;
    }
    bot.setCurrentGeneration(currentGen + 1);

    // Обновляем сумму в базе данных
    bot.setInvestmentSum(sum);
    
    // Пересчитываем и сохраняем новые уровни сетки
    var newLevels = TradingUtilsModule.calculateGridLevels(
        Boolean.TRUE.equals(bot.getLinearGrid()),
        Boolean.TRUE.equals(bot.getUniformInvestment()),
        bot.getStartPrice(),
        bot.getEndPrice(),
        bot.getGridsCount(),
        sum,
        appConfigurationService.getGridMultiplier(),
        18.38,
        symbolForGridBot(bot)
    );
    
    try {
        ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        bot.setSerializedGridLevels(mapper.writeValueAsString(newLevels));
    } catch (JsonProcessingException e) {
        throw new RuntimeException("Failed to serialize new grid levels: " + e.getMessage());
    }
    
    // Сохраняем изменения в базе
    CommonUtilsModule.runWithRetry(() -> gridBotRepository.save(bot), "changeBotInvestmentSum: save");
    
    // Обновляем worker с новой суммой инвестиций
    var worker = getBotWorker(botId);
    if (worker != null) {
        worker.setInvestmentSum(sum);
    }
    
    // Обновляем activeBotsMap
    activeBotsMap.put(botId, bot);
    
    NotificationModule.handleInfo(String.format("Investment sum changed to %s. Old orders continue with old amounts, new orders will use new amounts.",
        getDecimal(sum).toPlainString()));
}

private void saveTotals(Long botId) throws InterruptedException {
    var floatingProfit = getFloatingProfit(botId);
    var gridProfit = getGridProfit(botId);
    var bot = getBotById(botId);
    BigDecimal totalProfit = null;
    if (floatingProfit != null && gridProfit != null) {
        totalProfit = floatingProfit.add(gridProfit);
    }
    var total = TotalsDb.builder()
        .bot(bot)
        .totalProfit(totalProfit != null ? totalProfit.doubleValue() : 0)
        .gridProfit(gridProfit != null ? gridProfit.doubleValue() : 0)
        .floatingProfit(floatingProfit != null ? floatingProfit.doubleValue() : 0)
        .build();

    CommonUtilsModule.runWithRetry(() -> totalsRepository.save(total), "Saving totals");
}

public void deleteBot(long botId) throws InterruptedException {
    if (activeBotsMap.containsKey(botId)) {
        throw new RuntimeException(String.format("The bot id = %d is currently active. " +
            "Please stop it first.", botId));
    }
    CommonUtilsModule.runWithRetryV((Void) -> gridBotRepository.deleteBot(botId), "Bot deletion");
    disabledBotsMap.remove(botId);
    NotificationModule.handleInfo(String.format("Bot with id = %d has been deleted", botId));
}

public GridBotWorker getBotWorker(long botId) {
    return workersMap.get(botId);
}

public Collection<GridBotDb> getActiveBots() {
    return activeBotsMap.values();
}

public Collection<GridBotDb> getDisabledBots() {
    return disabledBotsMap.values();
}

public BigDecimal getTotalProfit(Long botId) {
    var bot = getBotById(botId);
    if (bot == null) {
        return getDecimal(0);
    }

    if (bot.getIsDisabled() == null || !bot.getIsDisabled()) {
        var currentAssetPrice = getBotWorker(botId).getCurrentAssetPriceProperty().get();
        var profit = gridBotRepository.getTotalProfit(bot.getId(), currentAssetPrice);
        return getDecimal(profit != null ? profit : 0);
    } else {
        return bot.getTotals() != null ? getDecimal(bot.getTotals().getTotalProfit())
            : getDecimal(0);
    }
}

public BigDecimal getGridProfit(Long botId) {
    var bot = getBotById(botId);
    if (bot == null) {
        return getDecimal(0);
    }

    if (bot.getIsDisabled() == null || !bot.getIsDisabled()) {
        var profit = gridBotRepository.getGridProfit(bot.getId());
        return getDecimal(profit != null ? profit : 0d);
    }
    else {
        return bot.getTotals() != null ? getDecimal(bot.getTotals().getGridProfit())
            : getDecimal(0d);
    }
}

public List<GridProfitPair> getGridProfitGroupedByGridPrice(Long botId) {
    var bot = getBotById(botId);
    if (bot == null || (bot.getIsDisabled() != null && bot.getIsDisabled())) {
        return List.of();
    }

    return gridBotRepository.getGridProfitGroupedByGridPrice(bot.getId());
}

public BigDecimal getFloatingProfit(long botId) {
    var bot = getBotById(botId);
    if (bot == null) {
        return getDecimal(0);
    }

    if (bot.getIsDisabled() == null || !bot.getIsDisabled()) {
        var currentAssetPrice = getBotWorker(botId).getCurrentAssetPriceProperty().get();
        var profit = gridBotRepository.getFloating(bot.getId(), currentAssetPrice);
        return getDecimal(profit != null ? profit : 0d);
    }
    else {
        return bot.getTotals() != null ? getDecimal(bot.getTotals().getGridProfit())
            : getDecimal(0d);
    }    
}

public List<GridLevelModule> getGridLevelsForBot(Long botId) {
    var bot = getBotById(botId);
    if (bot == null) {
        return List.of();
    }
    
    try {
        if (bot.getSerializedGridLevels() != null) {
            ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            return mapper.readValue(bot.getSerializedGridLevels(), 
                new TypeReference<List<GridLevelModule>>() {});
        }
    } catch (Exception e) {
        NotificationModule.handleError("Failed to deserialize grid levels: " + e.getMessage(), false);
    }
    
    return TradingUtilsModule.calculateGridLevels(
        Boolean.TRUE.equals(bot.getLinearGrid()),
        Boolean.TRUE.equals(bot.getUniformInvestment()),
        bot.getStartPrice(),
        bot.getEndPrice(),
        bot.getGridsCount(),
        bot.getInvestmentSum(),
        appConfigurationService.getGridMultiplier(),
        18.38,
        symbolForGridBot(bot)
    );
}

private GridBotDb getBotById(Long botId) {
    var bot = activeBotsMap.get(botId);
    if (bot != null) {
        return bot;
    }
    bot = disabledBotsMap.get(botId);
    if (bot != null) {
        return bot;
    }
    return gridBotRepository.findById(botId);
}

/** Активный, отключённый или загруженный из БД бот. */
public GridBotDb findBotOrNull(long botId) {
    return getBotById(botId);
}

private Disposable subscribeOnOrderEvents(GridBotWorker worker) {
    return worker.getOrderObservable()
        .doOnError(e -> NotificationModule.handleError(
            "Grid bor service subscribe order error: " + e.getMessage(), false))
        .subscribe(e -> orderObservable.onNext(new EventsModule.BotOrdersUpdatedEvent(e.getBot())));
}

private void cancelOrderSubscription(Long botId) {
    var disposable = finalWorkerObservableDescriptors.get(botId);
    if (disposable != null) {
        disposable.dispose();
        finalWorkerObservableDescriptors.remove(botId);
    }
}

public void shutdown() {
    stopAllActiveBots();
    orderObservable.onComplete();
}
}

