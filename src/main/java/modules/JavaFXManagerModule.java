//src/main/java/com/alex/andreiev/bn/gridbot/modules/JavaFXManagerModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре. Он независим и должен наследовать BaseModule
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import com.alex.andreiev.bn.gridbot.core.Core;
import com.alex.andreiev.bn.gridbot.core.Utils;
import com.alex.andreiev.bn.gridbot.controller.MainController;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Модуль управления JavaFX приложением
 * Связывает модульную архитектуру с UI
 */
public class JavaFXManagerModule extends BaseModule {
    
    private static JavaFXManagerModule instance;
    private Stage primaryStage;
    private MainController mainController;
    private ApplicationControllerModule appControllerModule;
    private final CountDownLatch initializationLatch = new CountDownLatch(1);
    private boolean isJavaFXInitialized = false;
    
    public JavaFXManagerModule() {
        super("JavaFXManager");
        instance = this;
    }
    
    @Override
    public void initialize() throws Exception {
        Utils.log("Инициализация модуля управления JavaFX...");
        
        // Получаем главный модуль приложения
        appControllerModule = getApplicationControllerModule();
        
        // Инициализируем JavaFX если еще не запущен
        initializeJavaFX();
        
        isInitialized = true;
        Utils.log("Модуль управления JavaFX инициализирован");
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"ApplicationController"};
    }
    
    @Override
    public int getLoadPriority() {
        return 160; // После ApplicationController
    }
    
    /**
     * Инициализация JavaFX
     */
    private void initializeJavaFX() throws Exception {
        if (isJavaFXInitialized) {
            return;
        }
        
        // Проверяем, запущен ли уже JavaFX
        if (Platform.isFxApplicationThread()) {
            Utils.log("JavaFX уже запущен, используем существующий поток");
            isJavaFXInitialized = true;
            return;
        }
        
        // Запускаем JavaFX в отдельном потоке
        Thread javaFXThread = new Thread(() -> {
            try {
                Utils.log("Запуск JavaFX Application...");
                
                // Создаем обертку для запуска JavaFX
                new JavaFXApplication().start(new Stage());
                
            } catch (Exception e) {
                Utils.logError("Ошибка запуска JavaFX: " + e.getMessage());
            }
        });
        
        javaFXThread.setDaemon(false);
        javaFXThread.setName("JavaFX-Manager-Thread");
        javaFXThread.start();
        
        // Ждем инициализации JavaFX
        if (!initializationLatch.await(10, TimeUnit.SECONDS)) {
            throw new Exception("JavaFX не удалось инициализировать за 10 секунд");
        }
        
        isJavaFXInitialized = true;
    }
    
    /**
     * Обертка для JavaFX Application
     */
    public static class JavaFXApplication extends Application {
        
        @Override
        public void start(Stage primaryStage) throws Exception {
            Utils.log("JavaFX Application.start() вызван");
            
            if (instance != null) {
                instance.primaryStage = primaryStage;
                instance.setupMainWindow(primaryStage);
                instance.initializationLatch.countDown();
            }
        }
        
        @Override
        public void stop() throws Exception {
            Utils.log("JavaFX Application.stop() вызван");
            super.stop();
        }
    }
    
    /**
     * Настройка главного окна
     */
    private void setupMainWindow(Stage stage) {
        try {
            Utils.log("Настройка главного окна...");
            
            // Загружаем FXML
            FXMLLoader fxmlLoader = new FXMLLoader(
                getClass().getResource("/com/alex/andreiev/bn/gridbot/main.fxml")
            );
            fxmlLoader.setController(new MainController());

            Parent root = fxmlLoader.load();
            mainController = fxmlLoader.getController();
            
            // Связываем контроллер с модулем приложения
            if (appControllerModule != null) {
                appControllerModule.bindToController(mainController);
                appControllerModule.setPrimaryStage(stage);
            }
            
            // Применяем стили (из существующего BNGridBot)
            applyStyles(root);
            
            // Создаем сцену
            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);
            
            // Настраиваем окно
            stage.initStyle(StageStyle.TRANSPARENT);
            stage.setTitle("Grid Bot - Modular Architecture");
            stage.setScene(scene);
            
            // Обработчики перетаскивания окна (упрощенная версия)
            setupDragHandlers(scene, stage);
            
            // Показываем окно
            stage.show();
            
            Utils.log("Главное окно успешно создано и отображено");
            
        } catch (IOException e) {
            Utils.logError("Ошибка загрузки FXML: " + e.getMessage());
            throw new RuntimeException("Failed to load main window", e);
        } catch (Exception e) {
            Utils.logError("Ошибка настройки главного окна: " + e.getMessage());
            throw new RuntimeException("Failed to setup main window", e);
        }
    }
    
    /**
     * Применение стилей (из BNGridBot)
     */
    private void applyStyles(Parent root) {
        try {
            // Применяем стили аналогично BNGridBot.start()
            // Здесь упрощенная версия, можно расширить
            
            Utils.log("Стили применены к главному окну");
        } catch (Exception e) {
            Utils.logWarning("Ошибка применения стилей: " + e.getMessage());
        }
    }
    
    /**
     * Настройка обработчиков перетаскивания
     */
    private void setupDragHandlers(Scene scene, Stage stage) {
        final double[] xOffset = {0};
        final double[] yOffset = {0};
        
        scene.setOnMousePressed(event -> {
            if (event.getSceneY() < 40) { // Только в области заголовка
                xOffset[0] = event.getSceneX();
                yOffset[0] = event.getSceneY();
            }
        });
        
        scene.setOnMouseDragged(event -> {
            if (yOffset[0] > 0 && yOffset[0] < 40 && xOffset[0] > 0) {
                stage.setX(event.getScreenX() - xOffset[0]);
                stage.setY(event.getScreenY() - yOffset[0]);
            }
        });
    }
    
    /**
     * Получение модуля управления приложением
     */
    private ApplicationControllerModule getApplicationControllerModule() {
        try {
            // Ищем среди загруженных модулей
            var core = Core.getInstance();
            var modules = core.getAllModules();
            
            for (var module : modules.values()) {
                if (module instanceof ApplicationControllerModule) {
                    return (ApplicationControllerModule) module;
                }
            }
            
            // Если не найден, создаем новый
            Utils.logWarning("ApplicationControllerModule не найден, создаем новый");
            ApplicationControllerModule newModule = new ApplicationControllerModule();
            newModule.initialize();
            return newModule;
            
        } catch (Exception e) {
            Utils.logError("Ошибка получения ApplicationControllerModule: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Выполнение действия в UI потоке
     */
    public void runOnUIThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
    
    /**
     * Получение главного контроллера
     */
    public MainController getMainController() {
        return mainController;
    }
    
    /**
     * Получение главной сцены
     */
    public Stage getPrimaryStage() {
        return primaryStage;
    }
    
    /**
     * Закрытие приложения
     */
    public void closeApplication() {
        runOnUIThread(() -> {
            try {
                if (primaryStage != null) {
                    primaryStage.close();
                }
                Platform.exit();
            } catch (Exception e) {
                Utils.logError("Ошибка закрытия приложения: " + e.getMessage());
            }
        });
    }
    
    /**
     * Статический доступ к экземпляру
     */
    public static JavaFXManagerModule getInstance() {
        return instance;
    }
    
    @Override
    public void shutdown() throws Exception {
        Utils.log("Завершение работы модуля управления JavaFX...");
        
        closeApplication();
        
        super.shutdown();
    }
}