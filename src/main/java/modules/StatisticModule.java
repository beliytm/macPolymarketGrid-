//src/main/java/com/alex/andreiev/bn/gridbot/modules/StatisticModule.java
package modules;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import modules.ModelDbModule.StatisticDb;
import modules.ModelDbModule.GridBotDb;
import modules.ViewModule.StatisticVw;
import com.alex.andreiev.bn.gridbot.service.GridBotService;
import com.alex.andreiev.bn.gridbot.service.OrderService;
import com.alex.andreiev.bn.gridbot.service.TradeService;
import static modules.MathUtilsModule.getDecimal;

/**
 * Модуль для управления статистикой ботов
 */
public class StatisticModule {
    
    private final StatisticRepositoryModule statisticRepository;
    private final TradeRepositoryModule tradeRepository;
    private final OrderRepositoryModule orderRepository;
    private final GridBotService gridBotService;
        
    public StatisticModule(StatisticRepositoryModule statisticRepository,
                        TradeRepositoryModule tradeRepository,
                        OrderRepositoryModule orderRepository,
                        GridBotService gridBotService) {
        this.statisticRepository = statisticRepository;
        this.tradeRepository = tradeRepository;
        this.orderRepository = orderRepository;
        this.gridBotService = gridBotService; // Может быть null при инициализации
    }
    
    /**
     * Сброс статистики для активного бота
     */
    public void resetBotStatistics(GridBotDb bot) throws InterruptedException {
        var logger = org.apache.logging.log4j.LogManager.getLogger(StatisticModule.class);
        
        try {
            logger.info("=== RESET BOT STATISTICS START ===");
            logger.info("Bot ID: {}, TradingPair: {}", bot.getId(), bot.getTradingPair());
            
            // 1. Сохраняем текущую статистику
            logger.info("Step 1: Getting current profits...");
            var currentTotalProfit = gridBotService.getTotalProfit(bot.getId());
            var currentGridProfit = gridBotService.getGridProfit(bot.getId());
            
            logger.info("Current profits - Total: {}, Grid: {}", currentTotalProfit, currentGridProfit);
            
            // 2. Создаем объект статистики с 4 основными полями
            logger.info("Step 2: Creating StatisticDb object...");
            var statistic = StatisticDb.builder()
                .botId(bot.getId())
                .tradePairs(bot.getTradingPair())
                .priceRange(String.format("%.4f - %.4f %s", 
                    bot.getStartPrice(), bot.getEndPrice(), bot.getOperationAsset()))
                .investmentSum(bot.getInvestmentSum())
                .gridCount(bot.getGridsCount())
                .createDate(bot.getCreationDate())
                .resetDate(Instant.now())
                .totalProfit(currentTotalProfit.doubleValue())
                .gridProfit(currentGridProfit.doubleValue())
                .build();
            
            logger.info("StatisticDb created: botId={}, tradePairs={}, investmentSum={}, gridCount={}, totalProfit={}, gridProfit={}", 
                statistic.getBotId(), 
                statistic.getTradePairs(),
                statistic.getInvestmentSum(),
                statistic.getGridCount(),
                statistic.getTotalProfit(),
                statistic.getGridProfit());
            
            // 3. Сохраняем в БД
            logger.info("Step 3: Saving to repository...");
            var savedStatistic = statisticRepository.save(statistic);
            logger.info("Statistic saved successfully! ID: {}", savedStatistic.getId());
            
            // 4. Очистка завершенных трейдов
            logger.info("Step 4: Clearing completed trades...");
            clearCompletedTrades(bot.getId());
            
            // 5. Очистка завершенных ордеров
            logger.info("Step 5: Clearing completed orders...");
            clearCompletedOrders(bot.getId());
            
            logger.info("=== RESET BOT STATISTICS SUCCESS ===");
            NotificationModule.handleInfo(String.format("Статистика бота %d сброшена и сохранена", bot.getId()));
            
        } catch (Exception e) {
            logger.error("=== RESET BOT STATISTICS FAILED ===", e);
            logger.error("Exception message: {}", e.getMessage());
            logger.error("Exception cause: {}", e.getCause());
            NotificationModule.handleError("Ошибка сброса статистики: " + e.getMessage(), true);
            throw e;
        }
    }
    
    /**
     * Очистка завершенных трейдов (пар которые отработали)
     */
    private void clearCompletedTrades(Long botId) throws InterruptedException {
        var allTrades = tradeRepository.findByBotId(botId);
        var tradesToDelete = allTrades.stream()
            .filter(trade -> {
                // Удаляем SELL трейды
                if (!trade.getIsBuyer()) {
                    return true;
                }
                // Удаляем BUY трейды с парным SELL (завершенные операции)
                return trade.getSellOrderId() != null;
            })
            .collect(Collectors.toList());
        
        for (var trade : tradesToDelete) {
            tradeRepository.delete(trade);
        }
        
        NotificationModule.handleInfo(String.format("Удалено %d завершенных трейдов", tradesToDelete.size()));
    }
    
    /**
     * Очистка завершенных ордеров
     */
    private void clearCompletedOrders(Long botId) throws InterruptedException {
        var allOrders = orderRepository.findAll().stream()
            .filter(order -> order.getGridBot().getId().equals(botId))
            .collect(Collectors.toList());
        
        var ordersToDelete = allOrders.stream()
            .filter(order -> {
                // Удаляем отмененные и истекшие ордера
                if (order.getStatus() == modules.TradeModule.OrderStatus.CANCELED || 
                    order.getStatus() == modules.TradeModule.OrderStatus.EXPIRED) {
                    return true;
                }
                
                // Удаляем завершенные пары BUY-SELL
                if (order.getStatus() == modules.TradeModule.OrderStatus.FILLED && 
                    order.getSide() == modules.TradeModule.OrderSide.SELL) {
                    // Это SELL ордер - проверяем есть ли связанный BUY
                    var linkedBuy = allOrders.stream()
                        .filter(buyOrder -> buyOrder.getSellOrder() != null && 
                               buyOrder.getSellOrder().getId().equals(order.getId()) &&
                               buyOrder.getStatus() == modules.TradeModule.OrderStatus.FILLED)
                        .findFirst();
                    return linkedBuy.isPresent();
                }
                
                if (order.getStatus() == modules.TradeModule.OrderStatus.FILLED && 
                    order.getSide() == modules.TradeModule.OrderSide.BUY &&
                    order.getSellOrder() != null &&
                    order.getSellOrder().getStatus() == modules.TradeModule.OrderStatus.FILLED) {
                    return true;
                }
                
                return false;
            })
            .collect(Collectors.toList());
        
        for (var order : ordersToDelete) {
            orderRepository.deleteOrder(order);
        }
        
        NotificationModule.handleInfo(String.format("Удалено %d завершенных ордеров", ordersToDelete.size()));
    }
    
    public List<StatisticVw> getAllStatistics() {
        var logger = org.apache.logging.log4j.LogManager.getLogger(StatisticModule.class);
        
        try {
            logger.info("=== GET ALL STATISTICS START ===");
            
            var result = statisticRepository.findAll().stream()
                .map(this::convertToView)
                .collect(Collectors.toList());
            
            logger.info("Retrieved {} statistics records", result.size());
            
            // ОПТИМИЗАЦИЯ: Очищаем кеш Hibernate после загрузки
            try {
                statisticRepository.clearSessionCache();
                logger.info("Hibernate session cache cleared");
            } catch (Exception e) {
                logger.warn("Could not clear session cache: {}", e.getMessage());
            }
            
            logger.info("=== GET ALL STATISTICS SUCCESS ===");
            return result;
            
        } catch (Exception e) {
            logger.error("=== GET ALL STATISTICS FAILED ===", e);
            logger.error("Error: {}", e.getMessage());
            throw new RuntimeException("Failed to get all statistics: " + e.getMessage(), e);
        }
    }
    
    public List<StatisticVw> getStatisticsByBotId(Long botId) {
        var logger = org.apache.logging.log4j.LogManager.getLogger(StatisticModule.class);
        
        try {
            logger.info("=== GET STATISTICS BY BOT ID START ===");
            logger.info("Bot ID: {}", botId);
            
            var result = statisticRepository.findByBotId(botId).stream()
                .map(this::convertToView)
                .collect(Collectors.toList());
            
            logger.info("Retrieved {} statistics records for bot {}", result.size(), botId);
            
            // ОПТИМИЗАЦИЯ: Очищаем кеш Hibernate после загрузки
            try {
                statisticRepository.clearSessionCache();
                logger.info("Hibernate session cache cleared");
            } catch (Exception e) {
                logger.warn("Could not clear session cache: {}", e.getMessage());
            }
            
            logger.info("=== GET STATISTICS BY BOT ID SUCCESS ===");
            return result;
            
        } catch (Exception e) {
            logger.error("=== GET STATISTICS BY BOT ID FAILED ===", e);
            logger.error("Error for bot {}: {}", botId, e.getMessage());
            throw new RuntimeException("Failed to get statistics for bot " + botId + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Конвертация в View модель
     */
    private StatisticVw convertToView(StatisticDb statistic) {
        return StatisticVw.builder()
            .id(statistic.getId())
            .botId(statistic.getBotId())
            .tradePairs(statistic.getTradePairs())
            .priceRange(statistic.getPriceRange())
            .investmentSum(statistic.getInvestmentSum())
            .gridCount(statistic.getGridCount())
            .createDate(statistic.getCreateDate())
            .resetDate(statistic.getResetDate())
            .totalProfit(statistic.getTotalProfit())
            .gridProfit(statistic.getGridProfit())
            .build();
    }
}