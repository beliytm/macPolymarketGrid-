package modules;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

/**
 * Удаляет всех ботов и связанные сделки/ордера из SQLite. Настройки ({@code application_properties}) не трогает.
 */
public final class TradingDataPurgeModule {
    private TradingDataPurgeModule() {}

    public static boolean isPurgeOnStartRequested() {
        return Boolean.getBoolean("gridbot.purgeBotsOnStart")
            || "1".equalsIgnoreCase(System.getenv("GRIDBOT_PURGE_BOTS"));
    }

    public static void purgeAll(SessionFactory sessionFactory) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                session.createMutationQuery("UPDATE orders o SET o.sellOrder = null").executeUpdate();
                session.createMutationQuery("DELETE FROM trades").executeUpdate();
                session.createMutationQuery("DELETE FROM statistics").executeUpdate();
                session.createMutationQuery("DELETE FROM orders").executeUpdate();
                session.createMutationQuery("DELETE FROM totals").executeUpdate();
                session.createMutationQuery("DELETE FROM bots").executeUpdate();
                tx.commit();
            } catch (RuntimeException e) {
                tx.rollback();
                throw e;
            }
        }
    }
}
