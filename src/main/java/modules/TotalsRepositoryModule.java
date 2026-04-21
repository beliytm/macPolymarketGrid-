//src/main/java/com/alex/andreiev/bn/gridbot/modules/TotalsRepositoryModule.java
package modules;

import modules.ModelDbModule.TotalsDb;
import jakarta.persistence.NoResultException;
import org.hibernate.SessionFactory;

import java.util.List;

public class TotalsRepositoryModule extends BaseRepositoryModule {
    public TotalsRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public List<TotalsDb> findAll() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM totals", TotalsDb.class)
                .getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public TotalsDb findByBotId(long botId) {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM totals WHERE bot.id = " + botId, TotalsDb.class)
                .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    public TotalsDb save(TotalsDb totalsDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var updatedTrade = session.merge(totalsDb);
            transaction.commit();
            return updatedTrade;
        }
    }

    public void delete(TotalsDb totalsDb) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.remove(totalsDb);
            transaction.commit();
        }
    }

    public void deleteAll() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM totals").executeUpdate();
            transaction.commit();
        }
    }
}