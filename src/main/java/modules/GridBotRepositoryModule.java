package modules;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import jakarta.persistence.NoResultException;

/**
 * Модуль репозитория для работы с грид-ботами
 */
public class GridBotRepositoryModule extends BaseRepositoryModule {

    private static final org.apache.logging.log4j.Logger log = 
    org.apache.logging.log4j.LogManager.getLogger(GridBotRepositoryModule.class);

    private final BotStatisticsModule statisticsModule;

    public GridBotRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
        this.statisticsModule = new BotStatisticsModule(sessionFactory);
    }

    public List<ModelDbModule.GridBotDb> findAllBots() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM bots", ModelDbModule.GridBotDb.class).getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public List<ModelDbModule.GridBotDb> findActiveBots() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM bots " +
                    "WHERE isDisabled = false OR isDisabled IS NULL", ModelDbModule.GridBotDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public List<ModelDbModule.GridBotDb> findDisabledBots() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM bots "
                    + "WHERE isDisabled = true", ModelDbModule.GridBotDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public ModelDbModule.GridBotDb findById(long id) {
        try (var session = sessionFactory.openSession()) {
            return session.find(ModelDbModule.GridBotDb.class, id);
        }
    }

    public ModelDbModule.GridBotDb save(ModelDbModule.GridBotDb gridBotDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var updatedBot = session.merge(gridBotDb);
            transaction.commit();
            return updatedBot;
        }
    }

    public ModelDbModule.GridBotDb refreshGridBot(ModelDbModule.GridBotDb gridBotDb) {
        try (var session = sessionFactory.openSession()) {
            session.refresh(gridBotDb);
        }
        return gridBotDb;
    }

    public void delete(ModelDbModule.GridBotDb gridBotDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.remove(gridBotDb);
            transaction.commit();
        }
    }

    public void deleteAllBots() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM bots").executeUpdate();
            transaction.commit();
        }
    }

    public void deleteBot(long botId) {
        Transaction transaction = null;
        var session = sessionFactory.openSession();
        try {
            transaction = session.beginTransaction();
            var jpql = "DELETE FROM trades " +
                "WHERE orderId IN (" +
                "    SELECT id " +
                "    FROM orders " +
                "    WHERE gridBot.id = :botId" +
                ")";

            var query = session.createMutationQuery(jpql);
            query.setParameter("botId", botId);
            query.executeUpdate();

            jpql = "DELETE FROM totals WHERE bot.id = :botId";
            query = session.createMutationQuery(jpql);
            query.setParameter("botId", botId);
            query.executeUpdate();

            jpql = "DELETE FROM orders WHERE gridBot.id = :botId";
            query = session.createMutationQuery(jpql);
            query.setParameter("botId", botId);
            query.executeUpdate();

            //delete bots
            jpql = "DELETE FROM bots WHERE id = :botId";
            query = session.createMutationQuery(jpql);
            query.setParameter("botId", botId);
            query.executeUpdate();

            transaction.commit();
        } catch (Exception e){
            if (transaction != null) {
                transaction.rollback();
            }
            throw e;
        } finally {
            session.close();
        }
    }

    public ModelDbModule.GridBotDb disableBot(ModelDbModule.GridBotDb gridBotDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            gridBotDb.setIsDisabled(true);
            gridBotDb.setDisablingDate(Instant.now());
            var updatedBot = session.merge(gridBotDb);
            transaction.commit();
            return updatedBot;
        }
    }

    public Double getTotalProfit(long botId, double currentPrice) {
        try {
            var stats = statisticsModule.getStatistics(botId, currentPrice);
            
            log.info("Bot {}: getTotalProfit() - Current price: {}, Total profit: {}", 
                botId, currentPrice, stats.totalProfit);
            log.info("Bot {}: Components - Grid profit: {}, Floating profit: {}, Sum: {}", 
                botId, stats.gridProfit, stats.floatingProfit, stats.totalProfit);
            
            return stats.totalProfit;
            
        } catch (Exception e) {
            log.error("Bot {}: getTotalProfit() - Error: {}", botId, e.getMessage(), e);
            return 0.0;
        }
    }

    public Double getGridProfit(long botId) {
        double result = statisticsModule.calculateGridProfit(botId);
        log.info("Bot {}: getGridProfit() - Grid profit: {}", botId, result);
        return result;
    }

    public List<ModelDbModule.GridProfitPair> getGridProfitGroupedByGridPrice(long botId) {
        try (var session = sessionFactory.openSession()) {
            var jpql = """
                SELECT o.gridPrice,
                    SUM(sell_trades.totalReceived - buy_trades.totalSpent)
                FROM orders o
                INNER JOIN (
                    SELECT SUM(t2.quoteQty + t2.convertedCommission) as totalSpent, t2.orderId as orderId
                    FROM trades t2
                    WHERE t2.botId = :botId AND t2.isBuyer
                    GROUP BY t2.orderId
                ) as buy_trades ON buy_trades.orderId = o.id
                INNER JOIN (
                    SELECT SUM(t.quoteQty - t.convertedCommission) as totalReceived, t.orderId as orderId
                    FROM trades t
                    WHERE t.botId = :botId AND NOT t.isBuyer
                    GROUP BY t.orderId
                ) as sell_trades ON sell_trades.orderId = o.sellOrder.id
                WHERE o.gridBot.id = :botId 
                    AND o.side = 'BUY' 
                    AND o.status = 'FILLED'
                    AND o.sellOrder IS NOT NULL
                    AND o.sellOrder.status = 'FILLED'
                GROUP BY o.gridPrice
                ORDER BY o.gridPrice ASC
                """;
            var query = session.createQuery(jpql, Object[].class);
            query.setParameter("botId", botId);
            
            return query.getResultList().stream()
                .map(row -> new ModelDbModule.GridProfitPair((Double) row[0], (Double) row[1]))
                .collect(java.util.stream.Collectors.toList());
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public Double getFloating(long botId, double currentPrice) {
        double result = statisticsModule.calculateFloatingProfit(botId, currentPrice);
        log.info("Bot {}: getFloating() - Current price: {}, Floating profit: {}", 
            botId, currentPrice, result);
        return result;
    }

    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }
}