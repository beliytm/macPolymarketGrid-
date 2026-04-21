package com.alex.andreiev.bn.gridbot;

import modules.HibernateConfigurationModule;
import modules.AppPropertyRepositoryModule;
import modules.TotalsRepositoryModule;
import modules.TradeRepositoryModule;
import modules.GridBotRepositoryModule;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.hibernate.SessionFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import modules.OrderRepositoryModule;

public class DbTest {

   protected static AppPropertyRepositoryModule appConfigurationRepository;
   protected static GridBotRepositoryModule gridBotRepository;
   protected static OrderRepositoryModule orderRepository;  // Временно
   protected static TradeRepositoryModule tradeRepository;
   protected static TotalsRepositoryModule totalsRepository;
   protected static SessionFactory sessionFactory;

   @BeforeAll
   static void setup() throws IOException {
       // Создаем директорию для тестовой БД если её нет
       Files.createDirectories(Path.of("test"));
       
       var hibernateConfig = new HibernateConfigurationModule("test/test.db");
       sessionFactory = hibernateConfig.getSessionFactory();
       appConfigurationRepository = new AppPropertyRepositoryModule(sessionFactory);
       gridBotRepository = new GridBotRepositoryModule(sessionFactory);
       orderRepository = new OrderRepositoryModule(sessionFactory);  // Временно
       tradeRepository = new TradeRepositoryModule(sessionFactory);
       totalsRepository = new TotalsRepositoryModule(sessionFactory);
   }

   @BeforeEach
   void tearUp() {
       cleanDB();
   }

   private void cleanDB() {
       appConfigurationRepository.deleteAllProperties();
       tradeRepository.deleteAll();
       orderRepository.deleteAllOrders();
       gridBotRepository.deleteAllBots();
       totalsRepository.deleteAll();
   }

   @AfterAll
   static void tearDown() throws IOException {
       if (sessionFactory != null) {
           sessionFactory.close();
       }
       try {
           Thread.sleep(100);
       } catch (InterruptedException e) {
           Thread.currentThread().interrupt();
       }
       Files.deleteIfExists(Path.of("test/test.db"));
   }
}