//src/main/java/com/alex/andreiev/bn/gridbot/modules/ApplicationControllerModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре. Он независим и должен наследовать BaseModule
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import com.alex.andreiev.bn.gridbot.core.Core;
import com.alex.andreiev.bn.gridbot.core.Utils;
import com.alex.andreiev.bn.gridbot.controller.MainController;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Главный модуль управления приложением
 * Заменяет логику MainController, управляет UI и бизнес-логикой
 */
public class ApplicationControllerModule extends BaseModule {
    
    private MainController mainController;
    private Stage primaryStage;
    private final Map<String, Object> applicationState;
    private final ObservableList<String> statusMessages;
    
    // Сервисы (будут инициализированы через другие модули)
    private Object gridBotService;
    private Object orderService;
    private Object tradeService;
    
    public ApplicationControllerModule() {
        super("ApplicationController");
        this.applicationState = new HashMap<>();
        this.statusMessages = FXCollections.observableArrayList();
    }
    
    @Override
    public void initialize() throws Exception {
        Utils.log("Инициализация главного модуля приложения...");
        
        // Инициализируем состояние приложения
        initializeApplicationState();
        
        // Подписываемся на события от модуля уведомлений
        subscribeToNotifications();
        
        isInitialized = true;
        Utils.log("Главный модуль приложения инициализирован");
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{
            "Notification", 
            "ModelMapper", 
            "Events",
            "AppConfigurationService"
        };
    }
    
    @Override
    public int getLoadPriority() {
        return 150; // Один из последних - требует многие другие модули
    }
    
    /**
     * Привязка к JavaFX контроллеру
     */
    public void bindToController(MainController controller) {
        this.mainController = controller;
        
        // Передаем состояние в контроллер
        if (controller != null) {
            // Здесь можно настроить привязки между модулем и контроллером
            Utils.log("Модуль привязан к MainController");
        }
    }
    
    /**
     * Установка главной сцены
     */
    public void setPrimaryStage(Stage stage) {
        this.primaryStage = stage;
        applicationState.put("primaryStage", stage);
    }
    
    /**
     * Инициализация состояния приложения
     */
    private void initializeApplicationState() {
        applicationState.put("isConnectedToPolymarket", false);
        applicationState.put("activeBots", FXCollections.observableArrayList());
        applicationState.put("disabledBots", FXCollections.observableArrayList());
        applicationState.put("selectedBot", null);
        applicationState.put("statusMessages", statusMessages);
        
        Utils.log("Состояние приложения инициализировано");
    }
    
    /**
     * Подключение к Polymarket (заглушка; реальное подключение в ConnectionManager).
     */
    public CompletableFuture<Boolean> connectToBinance() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Utils.log("Начинается подключение к Polymarket...");
                
                // Получаем модуль конфигурации
                var configModule = getRequiredModule("AppConfigurationService");
                
                // Проверяем наличие API ключей через рефлексию или интерфейс
                // (здесь упрощенная версия)
                
                addStatusMessage("Подключение к Polymarket...");
                
                // Имитируем процесс подключения
                Thread.sleep(2000);
                
                applicationState.put("isConnectedToPolymarket", true);
                addStatusMessage("Успешно подключено к Polymarket");
                
                Utils.log("Подключение к Polymarket завершено успешно");
                return true;
                
            } catch (Exception e) {
                Utils.logError("Ошибка подключения к Polymarket: " + e.getMessage());
                addStatusMessage("Ошибка подключения к Polymarket: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Отключение от Polymarket
     */
    public void disconnectFromBinance() {
        try {
            Utils.log("Отключение от Polymarket...");
            
            applicationState.put("isConnectedToPolymarket", false);
            addStatusMessage("Отключено от Polymarket");
            
            // Здесь можно добавить логику остановки всех ботов
            
        } catch (Exception e) {
            Utils.logError("Ошибка отключения от Polymarket: " + e.getMessage());
        }
    }
    
    /**
     * Создание нового грид-бота
     */
    public CompletableFuture<Boolean> createGridBot(String symbol, double startPrice, 
                                                   double endPrice, double investment, 
                                                   int gridCount) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Utils.log("Создание нового грид-бота для символа: " + symbol);
                
                // Здесь будет логика создания бота через сервисы
                addStatusMessage("Создание грид-бота для " + symbol + "...");
                
                // Имитируем создание
                Thread.sleep(1000);
                
                addStatusMessage("Грид-бот успешно создан для " + symbol);
                return true;
                
            } catch (Exception e) {
                Utils.logError("Ошибка создания грид-бота: " + e.getMessage());
                addStatusMessage("Ошибка создания грид-бота: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Остановка грид-бота
     */
    public CompletableFuture<Boolean> stopGridBot(long botId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Utils.log("Остановка грид-бота с ID: " + botId);
                
                addStatusMessage("Остановка грид-бота #" + botId + "...");
                
                // Здесь будет логика остановки через сервисы
                Thread.sleep(500);
                
                addStatusMessage("Грид-бот #" + botId + " остановлен");
                return true;
                
            } catch (Exception e) {
                Utils.logError("Ошибка остановки грид-бота: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Получение состояния приложения
     */
    @SuppressWarnings("unchecked")
    public <T> T getApplicationState(String key, T defaultValue) {
        return (T) applicationState.getOrDefault(key, defaultValue);
    }
    
    /**
     * Установка состояния приложения
     */
    public void setApplicationState(String key, Object value) {
        applicationState.put(key, value);
    }
    
    /**
     * Добавление сообщения в статус
     */
    public void addStatusMessage(String message) {
        String timestampedMessage = Utils.getCurrentTimestamp() + " " + message;
        
        Platform.runLater(() -> {
            statusMessages.add(0, timestampedMessage);
            
            // Ограничиваем количество сообщений
            if (statusMessages.size() > 1000) {
                statusMessages.remove(statusMessages.size() - 1);
            }
        });
    }
    
    /**
     * Получение списка статусных сообщений
     */
    public ObservableList<String> getStatusMessages() {
        return statusMessages;
    }
    
    /**
     * Подписка на уведомления от модуля Notification
     */
    private void subscribeToNotifications() {
        try {
            // Здесь можно подписаться на события от NotificationModule
            // if (modules.NotificationModule.getObservable() != null) { ... }
            Utils.log("Подписка на уведомления настроена");
        } catch (Exception e) {
            Utils.logWarning("Не удалось настроить подписку на уведомления: " + e.getMessage());
        }
    }
    
    /**
     * Получение требуемого модуля с проверкой
     */
    private Object getRequiredModule(String moduleName) {
        var module = Core.getInstance().getModule(moduleName);
        if (module == null || !module.isReady()) {
            throw new RuntimeException("Required module is not available: " + moduleName);
        }
        return module;
    }
    
    /**
     * Корректное завершение работы приложения
     */
    public void shutdownApplication() {
        try {
            Utils.log("Завершение работы приложения...");
            
            disconnectFromBinance();
            
            // Останавливаем все боты
            addStatusMessage("Завершение работы всех ботов...");
            
            // Закрываем JavaFX
            Platform.runLater(() -> {
                if (primaryStage != null) {
                    primaryStage.close();
                }
                Platform.exit();
            });
            
        } catch (Exception e) {
            Utils.logError("Ошибка при завершении работы приложения: " + e.getMessage());
        }
    }
    
    @Override
    public void shutdown() throws Exception {
        Utils.log("Завершение работы модуля управления приложением...");
        
        shutdownApplication();
        
        super.shutdown();
    }
}