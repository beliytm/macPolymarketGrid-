//src/main/java/com/alex/andreiev/bn/gridbot/modules/StatisticRepositoryModule.java
package modules;

import modules.ModelDbModule.StatisticDb;
import org.hibernate.SessionFactory;
import jakarta.persistence.NoResultException;
import java.util.List;

/**
 * Модуль репозитория для работы со статистикой сброшенных ботов
 */
public class StatisticRepositoryModule extends BaseRepositoryModule {
    
    public StatisticRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public List<StatisticDb> findAll() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM statistics ORDER BY resetDate DESC", StatisticDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public StatisticDb save(StatisticDb statisticDb) {
        var logger = org.apache.logging.log4j.LogManager.getLogger(StatisticRepositoryModule.class);
        
        try {
            logger.info("=== SAVING STATISTIC START ===");
            logger.info("StatisticDb to save: botId={}, tradePairs={}, resetDate={}, totalProfit={}, gridProfit={}", 
                statisticDb.getBotId(), 
                statisticDb.getTradePairs(), 
                statisticDb.getResetDate(), 
                statisticDb.getTotalProfit(),
                statisticDb.getGridProfit());
            
            try (var session = sessionFactory.openSession()) {
                logger.info("Session opened");
                
                var transaction = session.beginTransaction();
                logger.info("Transaction started");
                
                var updatedStatistic = session.merge(statisticDb);
                logger.info("Entity merged. ID after merge: {}", updatedStatistic.getId());
                
                transaction.commit();
                logger.info("Transaction committed successfully");
                
                logger.info("=== SAVING STATISTIC SUCCESS ===");
                logger.info("Saved statistic: id={}, botId={}, resetDate={}", 
                    updatedStatistic.getId(), 
                    updatedStatistic.getBotId(), 
                    updatedStatistic.getResetDate());
                
                return updatedStatistic;
            }
        } catch (Exception e) {
            logger.error("=== SAVING STATISTIC FAILED ===", e);
            logger.error("Error details: {}", e.getMessage());
            throw e;
        }
    }

    public void delete(StatisticDb statisticDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.remove(statisticDb);
            transaction.commit();
        }
    }

    public void deleteAll() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM statistics").executeUpdate();
            transaction.commit();
        }
    }

    public List<StatisticDb> findByBotId(Long botId) {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM statistics WHERE botId = :botId ORDER BY resetDate DESC", StatisticDb.class)
                .setParameter("botId", botId)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }
}