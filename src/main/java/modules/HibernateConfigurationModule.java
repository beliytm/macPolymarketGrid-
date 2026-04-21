//src/main/java/com/alex/andreiev/bn/gridbot/modules/HibernateConfigurationModule.java
package modules;

import modules.ModelDbModule.*;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Модуль конфигурации Hibernate
 */
@Getter
@Log4j2
public class HibernateConfigurationModule {
    private final SessionFactory sessionFactory;
    private final String dbPath;

    public HibernateConfigurationModule(String dbPath) {
        this.dbPath = dbPath;
        this.sessionFactory = buildSessionFactory();
    }

    private SessionFactory buildSessionFactory() {
        try {
            createDatabaseDirectory(dbPath);
            var properties = getHibernateProperties();

            var standardRegistry = new StandardServiceRegistryBuilder()
                .applySettings(properties)
                .build();

            return new MetadataSources(standardRegistry)
                .addAnnotatedClasses(ModelDbModule.ApplicationProp.class, ModelDbModule.GridBotDb.class, ModelDbModule.OrderDb.class,
                    ModelDbModule.TradeDb.class, ModelDbModule.TotalsDb.class, ModelDbModule.StatisticDb.class)
                .buildMetadata()
                .buildSessionFactory();

        } catch (Exception ex) {
            System.err.println("Initial SessionFactory creation failed." + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    private Properties getHibernateProperties() {
        var properties = new Properties();

        properties.put("hibernate.connection.provider_class", "com.zaxxer.hikari.hibernate.HikariConnectionProvider");
        properties.put("hibernate.hikari.dataSourceClassName", "org.sqlite.SQLiteDataSource");
        properties.put("hibernate.hikari.dataSource.url", "jdbc:sqlite:" + dbPath);
        properties.put("hibernate.hikari.connectionInitSql", "PRAGMA journal_mode=WAL; PRAGMA synchronous = normal; PRAGMA foreign_keys = ON;");
        properties.put("hibernate.hikari.idleTimeout", "30000");
        properties.put("hibernate.hikari.maximumPoolSize", "1");
        properties.put("hibernate.hikari.minimumIdle", "1");

        properties.put("hibernate.connection.url", "jdbc:sqlite:" + dbPath);
        properties.put("hibernate.dialect", "org.hibernate.community.dialect.SQLiteDialect");
        properties.put("hibernate.hbm2ddl.auto", "update");
        properties.put("hibernate.connection.foreign_keys", "true");
        properties.put("hibernate.enable_lazy_load_no_trans", "true");
        
        properties.put("hibernate.connection.isolation", "2");
        properties.put("hibernate.jdbc.batch_size", "1");
        properties.put("hibernate.order_inserts", "false");
        properties.put("hibernate.order_updates", "false");
        
        return properties;
    }

    private void createDatabaseDirectory(String directory) throws IOException {
        var directoryPath = Path.of(directory).getParent();
        if (directoryPath != null) {
            Files.createDirectories(directoryPath);
            
            try {
                directoryPath.toFile().setWritable(true);
                directoryPath.toFile().setReadable(true);
            } catch (Exception e) {
                log.warn("Could not set directory permissions: " + e.getMessage());
            }
        }
        
        var dbFile = Path.of(directory).toFile();
        if (dbFile.exists()) {
            try {
                dbFile.setWritable(true);
                dbFile.setReadable(true);
            } catch (Exception e) {
                log.warn("Could not set database file permissions: " + e.getMessage());
            }
        }
    }
}