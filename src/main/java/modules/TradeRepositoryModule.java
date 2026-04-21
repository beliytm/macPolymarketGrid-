//src/main/java/com/alex/andreiev/bn/gridbot/modules/TradeRepositoryModule.java
package modules;

import modules.ModelDbModule.OrderDb;
import modules.ModelDbModule.TradeDb;
import jakarta.persistence.NoResultException;
import org.hibernate.SessionFactory;

import java.util.List;

public class TradeRepositoryModule extends BaseRepositoryModule {
    public TradeRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public List<TradeDb> findAll() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM trades", TradeDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public List<TradeDb> findByOrderId(long orderId) {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery(String.format("FROM trades WHERE orderId = %d", orderId),
                    TradeDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public TradeDb save(TradeDb tradeDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var updatedTrade = session.merge(tradeDb);
            transaction.commit();
            return updatedTrade;
        }
    }

    public void saveAll(List<TradeDb> tradeDbList) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            for (var tradeDb : tradeDbList) {
                session.merge(tradeDb);
            }
            transaction.commit();
        }
    }

    public void delete(TradeDb tradeDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.remove(tradeDb);
            transaction.commit();
        }
    }

    public void deleteAll() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM trades").executeUpdate();
            transaction.commit();
        }
    }

    public Double getProfitWithNotClosedTrades(long botId) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "SELECT SUM(CASE WHEN isBuyer THEN quoteQty ELSE -quoteQty END) " +
                "FROM trades " +
                "WHERE botId = :botId";

            var query = session.createQuery(jpql, Double.class);
            query.setParameter("botId", botId);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    public List<TradeDb> getTradesSortedByIsBuyerAndTime(long botId, int page, int pageSize) {
        try (var session = sessionFactory.openSession()) {
            var offset = pageSize * (page-1);
            var jpql = """
                SELECT * FROM trades t
                WHERE t.order_id IN (
                    SELECT order_id FROM trades
                    WHERE bot_id = :botId AND is_buyer
                    GROUP BY order_id
                    ORDER BY time DESC
                    LIMIT :offset, :pageSize
                )
                UNION
                SELECT * FROM trades t
                WHERE t.order_id IN (
                    SELECT sell_order_id FROM trades
                    WHERE bot_id = :botId AND is_buyer
                    GROUP BY order_id
                    ORDER BY time DESC
                    LIMIT :offset, :pageSize
                )
                ORDER BY is_buyer DESC, time DESC
                """;
            var query = session.createNativeQuery(jpql, TradeDb.class);
            query.setParameter("offset", offset);
            query.setParameter("pageSize", pageSize);
            query.setParameter("botId", botId);
            return query.getResultList();
        } catch (NoResultException e) {
            return null;
        }
    }

    public long getTradePairsCount(long botId) {
        try (var session = sessionFactory.openSession()) {
            var jpql = """
                SELECT COUNT(DISTINCT(orderId)) FROM trades
                WHERE botId = :botId AND isBuyer
                """;
            var query = session.createQuery(jpql, Long.class);
            query.setParameter("botId", botId);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return 0;
        }
    }

    public int updateSellOrderId(OrderDb buyOrder, OrderDb sellOrder) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var affectedRows = session.createMutationQuery(
                String.format("UPDATE trades " +
                    "SET sellOrderId = %d " +
                    "WHERE orderId = %d ",
                        sellOrder.getId(), buyOrder.getId()))
                .executeUpdate();
            transaction.commit();
            return affectedRows;
        }
    }

    /**
     * Находит все трейды для указанного бота
     * @param botId ID бота
     * @return список трейдов для данного бота
     */
    public List<TradeDb> findByBotId(Long botId) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "FROM trades WHERE botId = :botId ORDER BY time DESC";
            return session.createQuery(jpql, TradeDb.class)
                .setParameter("botId", botId)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }
}