//src/main/java/com/alex/andreiev/bn/gridbot/modules/OrderRepositoryModule.java
package modules;

import java.util.List;
import java.util.Optional;

import org.hibernate.SessionFactory;
import jakarta.persistence.NoResultException;

import static modules.MathUtilsModule.getDecimal;

/**
 * Модуль репозитория для работы с ордерами
 */
public class OrderRepositoryModule extends BaseRepositoryModule {
    public OrderRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public List<ModelDbModule.OrderDb> findAll() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM orders", ModelDbModule.OrderDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public List<ModelDbModule.OrderDb> findActiveOrders() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery(String.format("FROM orders " +
                            "WHERE status IN ('%s', '%s')", TradeModule.OrderStatus.NEW.name(),
                        TradeModule.OrderStatus.PARTIALLY_FILLED.name()),
                    ModelDbModule.OrderDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public List<ModelDbModule.OrderDb> findFilledOrders() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery(String.format("FROM orders " +
                        "WHERE status = '%s'", TradeModule.OrderStatus.FILLED.name()),
                    ModelDbModule.OrderDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public ModelDbModule.OrderDb findById(long orderId) {
        try (var session = sessionFactory.openSession()) {
            return session.get(ModelDbModule.OrderDb.class, orderId);
        } catch (NoResultException e) {
            return null;
        }
    }

    public ModelDbModule.OrderDb save(ModelDbModule.OrderDb orderDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var updatedOrder = session.merge(orderDb);
            transaction.commit();
            return updatedOrder;
        }
    }

    public void deleteOrder(ModelDbModule.OrderDb orderDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.remove(orderDb);
            transaction.commit();
        }
    }

    public void deleteAllOrders() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM orders").executeUpdate();
            transaction.commit();
        }
    }

    public ModelDbModule.OrderDb findUnParentedBuyOrderByBotIdAndPrice(long botId, double gridPrice) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "FROM orders " +
                "WHERE gridBot.id = :botId AND side = :side AND gridPrice = :gridPrice " +
                "AND sellOrder IS NULL";
                
            var query = session.createQuery(jpql, ModelDbModule.OrderDb.class);
            query.setParameter("botId", botId);
            query.setParameter("side", TradeModule.OrderSide.BUY);
            query.setParameter("gridPrice", gridPrice);
            
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    public List<ModelDbModule.OrderDb> findUnParentedFilledBuyOrdersByBotId(long botId) {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery(
                String.format("FROM orders " +
                        "WHERE gridBot.id = %d AND side = '%s' AND status = '%s' " +
                        "AND sellOrder IS NULL",
                    botId, TradeModule.OrderSide.BUY.name(), TradeModule.OrderStatus.FILLED.name()),
                ModelDbModule.OrderDb.class).getResultList();
        } catch (NoResultException e) {
            return null;
        }
    }

    public int updateSellOrderForBuyOrder(long botId, double gridPrice, long parentId) {
        NotificationModule.handleInfo(String.format(
            "Try to update sell order: botId = %d, gridPrice = %s, parentId = %d",
            botId, getDecimal(gridPrice).toPlainString(), parentId));
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var affectedRows = session.createMutationQuery(
                String.format("UPDATE orders " +
                        "SET sellOrder.id = %d " +
                        "WHERE gridBot.id = %d AND side = '%s' AND gridPrice=%s " +
                        "AND sellOrder IS NULL",
                    parentId, botId, TradeModule.OrderSide.BUY.name(), getDecimal(gridPrice).toPlainString()))
                .executeUpdate();
            transaction.commit();
            return affectedRows;
        }
    }

    public Double getActiveSellsQty(long botId) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "SELECT SUM(CASE WHEN status = 'PARTIALLY_FILLED' THEN origQty - executedQty ELSE origQty END) " +
                "FROM orders " +
                "WHERE gridBot.id = :botId AND status not IN ('FILLED', 'CANCELLED') AND side = 'SELL'";

            var query = session.createQuery(jpql, Double.class);
            query.setParameter("botId", botId);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    public Optional<ModelDbModule.OrderDb> getNonPairedBuyOrder(long botId, double gridPrice) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "FROM orders " +
                "WHERE gridBot.id = :botId AND gridPrice = :gridPrice AND side = 'BUY' " +
                "AND status = 'FILLED' AND sellOrder IS NULL";

            var query = session.createQuery(jpql, ModelDbModule.OrderDb.class);
            query.setParameter("botId", botId);
            query.setParameter("gridPrice", gridPrice);
            return Optional.of(query.getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    public ModelDbModule.OrderDb cancelOrder(ModelDbModule.OrderDb order) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            order.setStatus(TradeModule.OrderStatus.CANCELED);
            var retOrder = session.merge(order);
            transaction.commit();
            return retOrder;
        } catch (NoResultException e) {
            return null;
        }
    }

    public Optional<ModelDbModule.OrderDb> getOrderBySellOrder(ModelDbModule.OrderDb sellOrder) {
        try (var session = sessionFactory.openSession()) {
            String jpql = "FROM orders WHERE sellOrder.id = :orderId AND sellOrder IS NOT NULL";

            var query = session.createQuery(jpql, ModelDbModule.OrderDb.class);
            query.setParameter("orderId", sellOrder.getId());
            query.setMaxResults(1);
            var results = query.getResultList();
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }
}