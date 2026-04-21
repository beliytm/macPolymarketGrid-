//src/main/java/com/alex/andreiev/bn/gridbot/modules/AppPropertyRepositoryModule.java
package modules;

import modules.ModelDbModule.ApplicationProp;
import jakarta.persistence.NoResultException;
import lombok.extern.log4j.Log4j2;
import org.hibernate.SessionFactory;

import java.util.List;

@Log4j2
public class AppPropertyRepositoryModule extends BaseRepositoryModule {
    public AppPropertyRepositoryModule(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public List<ApplicationProp> findAllConfigurationItems() {
        try (var session = sessionFactory.openSession()) {
            return session.createQuery("FROM application_properties",
                ApplicationProp.class).getResultList();
        } catch (NoResultException e) {
            return List.of();
        }
    }

    public ApplicationProp saveProperty(ApplicationProp applicationProp) {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            var refreshedProp = session.merge(applicationProp);
            transaction.commit();
            return refreshedProp;
        }
    }

    public void deleteAllProperties() {
        try (var session = sessionFactory.openSession()) {
            var transaction = session.beginTransaction();
            session.createMutationQuery("DELETE FROM application_properties").executeUpdate();
            transaction.commit();
        }
    }
}