//src/main/java/com/alex/andreiev/bn/gridbot/modules/BaseRepositoryModule.java
package modules;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.hibernate.SessionFactory;

@Getter
@Log4j2
@RequiredArgsConstructor
public class BaseRepositoryModule {
    
    protected final SessionFactory sessionFactory;
    
    protected void executeWithRetry(Runnable operation, String operationName) {
        int maxRetries = 3;
        int attempt = 0;
        
        while (attempt < maxRetries) {
            try {
                operation.run();
                return;
            } catch (Exception e) {
                attempt++;
                if (attempt >= maxRetries) {
                    log.error("Failed to execute {} after {} attempts: {}", operationName, maxRetries, e.getMessage());
                    throw e;
                }
                log.warn("Attempt {} failed for {}: {}, retrying...", attempt, operationName, e.getMessage());
                try {
                    Thread.sleep(100 * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(ie);
                }
            }
        }
    }

    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * Очистка кеша Hibernate сессии
     * ОПТИМИЗАЦИЯ: Предотвращает memory leak и гарантирует свежие данные
     */
    public void clearSessionCache() {
        try {
            var session = sessionFactory.getCurrentSession();
            if (session != null && session.isOpen()) {
                session.clear();
            }
        } catch (Exception e) {
            // Если сессия не открыта - это нормально
        }
    }

}