package modules;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.SessionFactory;

/**
 * Модуль для расчета всей статистики бота.
 * Централизует всю логику подсчета прибыли, убытков и других метрик.
 */
public class BotStatisticsModule {
    
    private static final Logger log = LogManager.getLogger(BotStatisticsModule.class);
    
    private final SessionFactory sessionFactory;
    
    public BotStatisticsModule(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }
    
    /**
     * Получить полную статистику бота
     */
    public BotStatistics getStatistics(long botId, double currentPrice) {
        try {
            double gridProfit = calculateGridProfit(botId);
            double floatingProfit = calculateFloatingProfit(botId, currentPrice);
            double totalProfit = gridProfit + floatingProfit;
            
            log.info("Bot {}: Statistics - Grid: {}, Floating: {}, Total: {}", 
                botId, gridProfit, floatingProfit, totalProfit);
            
            return new BotStatistics(gridProfit, floatingProfit, totalProfit);
            
        } catch (Exception e) {
            log.error("Bot {}: Error calculating statistics: {}", botId, e.getMessage(), e);
            return new BotStatistics(0.0, 0.0, 0.0);
        }
    }
    
    /**
     * Реализованная прибыль от закрытых пар BUY-SELL ордеров.
     */
    public double calculateGridProfit(long botId) {
        try (var session = sessionFactory.openSession()) {
            var sql = """
                SELECT COALESCE(SUM(sell_total - buy_total), 0.0) as grid_profit
                FROM (
                    SELECT 
                        o_buy.id as buy_order_id,
                        COALESCE(SUM(t_buy.price * t_buy.qty), 0) as buy_total,
                        o_sell.id as sell_order_id,
                        COALESCE(SUM(t_sell.price * t_sell.qty), 0) as sell_total
                    FROM orders o_buy
                    INNER JOIN orders o_sell ON o_buy.sell_order_id = o_sell.id
                    LEFT JOIN trades t_buy ON t_buy.order_id = o_buy.id AND t_buy.is_buyer = 1
                    LEFT JOIN trades t_sell ON t_sell.order_id = o_sell.id AND t_sell.is_buyer = 0
                    WHERE o_buy.bot_id = :botId
                        AND o_buy.side = 'BUY'
                        AND o_buy.status = 'FILLED'
                        AND o_sell.status = 'FILLED'
                    GROUP BY o_buy.id, o_sell.id
                ) as paired_orders
                """;
            
            var query = session.createNativeQuery(sql, Double.class);
            query.setParameter("botId", botId);
            var result = query.getSingleResult();
            
            return result != null ? result : 0.0;
            
        } catch (Exception e) {
            log.error("Bot {}: Error calculating grid profit: {}", botId, e.getMessage(), e);
            return 0.0;
        }
    }
    
    /**
     * Нереализованная прибыль от открытых позиций.
     */
    public double calculateFloatingProfit(long botId, double currentPrice) {
        try (var session = sessionFactory.openSession()) {
            var sql = """
                SELECT 
                    COALESCE(SUM(t.price * t.qty), 0) as buy_total,
                    COALESCE(SUM(t.qty), 0) as buy_qty
                FROM orders o
                LEFT JOIN trades t ON t.order_id = o.id AND t.is_buyer = 1
                WHERE o.bot_id = :botId
                    AND o.side = 'BUY'
                    AND o.status = 'FILLED'
                    AND (o.sell_order_id IS NULL OR o.sell_order_id = 0
                         OR NOT EXISTS (
                             SELECT 1 FROM orders sell_o 
                             WHERE sell_o.id = o.sell_order_id 
                             AND sell_o.status = 'FILLED'
                         ))
                """;
            
            var query = session.createNativeQuery(sql, Object[].class);
            query.setParameter("botId", botId);
            var results = query.getResultList();
            
            if (results.isEmpty()) {
                return 0.0;
            }
            
            double totalFloating = 0.0;
            
            for (Object[] row : results) {
                double buyTotal = ((Number) row[0]).doubleValue();
                double buyQty = ((Number) row[1]).doubleValue();
                
                if (buyQty > 0) {
                    double avgBuyPrice = buyTotal / buyQty;
                    double profit = (currentPrice - avgBuyPrice) * buyQty;
                    totalFloating += profit;
                }
            }
            
            return totalFloating;
            
        } catch (Exception e) {
            log.error("Bot {}: Error calculating floating profit: {}", botId, e.getMessage(), e);
            return 0.0;
        }
    }
    
    /**
     * Получить количество выполненных циклов (пар BUY-SELL)
     */
    public int getCompletedCycles(long botId) {
        try (var session = sessionFactory.openSession()) {
            var sql = """
                SELECT COUNT(*) as cycle_count
                FROM orders o_buy
                INNER JOIN orders o_sell ON o_buy.sell_order_id = o_sell.id
                WHERE o_buy.bot_id = :botId
                    AND o_buy.side = 'BUY'
                    AND o_buy.status = 'FILLED'
                    AND o_sell.status = 'FILLED'
                """;
            
            var query = session.createNativeQuery(sql, Integer.class);
            query.setParameter("botId", botId);
            var result = query.getSingleResult();
            
            return result != null ? result : 0;
            
        } catch (Exception e) {
            log.error("Bot {}: Error counting completed cycles: {}", botId, e.getMessage(), e);
            return 0;
        }
    }
    
    /**
     * Получить количество открытых позиций
     */
    public int getOpenPositions(long botId) {
        try (var session = sessionFactory.openSession()) {
            var sql = """
                SELECT COUNT(*) as open_count
                FROM orders o
                WHERE o.bot_id = :botId
                    AND o.side = 'BUY'
                    AND o.status = 'FILLED'
                    AND (o.sell_order_id IS NULL OR o.sell_order_id = 0
                         OR NOT EXISTS (
                             SELECT 1 FROM orders sell_o 
                             WHERE sell_o.id = o.sell_order_id 
                             AND sell_o.status = 'FILLED'
                         ))
                """;
            
            var query = session.createNativeQuery(sql, Integer.class);
            query.setParameter("botId", botId);
            var result = query.getSingleResult();
            
            return result != null ? result : 0;
            
        } catch (Exception e) {
            log.error("Bot {}: Error counting open positions: {}", botId, e.getMessage(), e);
            return 0;
        }
    }
    
    /**
     * Получить среднюю прибыль на цикл
     */
    public double getAverageProfitPerCycle(long botId) {
        try {
            int cycles = getCompletedCycles(botId);
            if (cycles == 0) {
                return 0.0;
            }
            
            double gridProfit = calculateGridProfit(botId);
            return gridProfit / cycles;
            
        } catch (Exception e) {
            log.error("Bot {}: Error calculating average profit per cycle: {}", botId, e.getMessage(), e);
            return 0.0;
        }
    }
    
    /**
     * Класс для хранения статистики бота
     */
    public static class BotStatistics {
        public final double gridProfit;
        public final double floatingProfit;
        public final double totalProfit;
        
        public BotStatistics(double gridProfit, double floatingProfit, double totalProfit) {
            this.gridProfit = gridProfit;
            this.floatingProfit = floatingProfit;
            this.totalProfit = totalProfit;
        }
        
        @Override
        public String toString() {
            return String.format("BotStatistics{grid=%.4f, floating=%.4f, total=%.4f}", 
                gridProfit, floatingProfit, totalProfit);
        }
    }
}