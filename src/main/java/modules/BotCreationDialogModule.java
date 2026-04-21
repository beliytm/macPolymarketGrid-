//src/main/java/com/alex/andreiev/bn/gridbot/modules/BotCreationDialogModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import com.alex.andreiev.bn.gridbot.BNGridBot;
import com.alex.andreiev.bn.gridbot.controller.CreateBotController;

import java.util.Collections;
import java.util.function.Consumer;

/**
 * Модуль для управления диалогом создания ботов
 * Обрабатывает создание и отображение окна создания нового бота
 */
public class BotCreationDialogModule {
    
    /**
     * Класс для хранения координат перетаскивания
     */
    private static class Delta { 
        double x, y; 
    }
    
    /**
     * Показывает диалог создания бота
     * @param connectionManager менеджер подключений
     * @param onBotCreatedCallback callback для обработки созданного бота
     */
    public static void showCreateBotDialog(ConnectionManagerModule connectionManager, 
                                         Consumer<modules.ModelDbModule.GridBotDb> onBotCreatedCallback) {
        try {
            if (!connectionManager.isConnected() || connectionManager.getGridBotService() == null) {
                NotificationModule.handleWarning("Сначала подключитесь к Polymarket (Connect).", true);
                return;
            }
            var fxmlLoader = new FXMLLoader(BNGridBot.class.getResource("createBot.fxml"));
            var markets = connectionManager.getPolymarketMarkets();
            if (markets == null) {
                markets = Collections.emptyList();
            }
            var controller = new CreateBotController(markets, connectionManager.getGridBotService(),
                connectionManager::searchPolymarketMarkets);
            fxmlLoader.setController(controller);
            Parent content = fxmlLoader.load();
            
            // Создаем заголовочную панель
            HBox titleBar = createTitleBar();
            
            // Применяем стили к содержимому
            applyDarkTheme(content);
            
            // Создаем основную структуру окна
            VBox root = createMainContainer(titleBar, content);
            
            // Создаем и настраиваем сцену и окно
            Scene scene = new Scene(root);
            Stage stage = createStage(scene);
            
            // Настраиваем обработчики событий
            setupEventHandlers(titleBar, stage);
            
            stage.showAndWait();
            
            // Проверяем результат создания бота
            var createdBot = controller.getCreatedGridBotDb();
            if (createdBot != null && onBotCreatedCallback != null) {
                onBotCreatedCallback.accept(createdBot);
            }
            
        } catch (Exception e) {
            NotificationModule.handleError("Ошибка окна создания бота: " + describeException(e), true);
            e.printStackTrace();
        }
    }

    private static String describeException(Throwable e) {
        if (e.getMessage() != null && !e.getMessage().isBlank()) {
            return e.getMessage();
        }
        if (e.getCause() != null) {
            if (e.getCause().getMessage() != null && !e.getCause().getMessage().isBlank()) {
                return e.getCause().getMessage();
            }
            return e.getCause().getClass().getSimpleName();
        }
        return e.getClass().getSimpleName();
    }
    
    /**
     * Создает заголовочную панель с кнопкой закрытия
     */
    private static HBox createTitleBar() {
        HBox titleBar = new HBox();
        titleBar.setStyle("-fx-background-color: #121212; -fx-padding: 5 10 5 10;");
        titleBar.setPrefHeight(30);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        
        Label titleLabel = new Label("Create New Bot");
        titleLabel.setTextFill(javafx.scene.paint.Color.web("#1BB394"));
        titleLabel.setStyle("-fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        Button closeButton = new Button("✕");
        closeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        titleBar.getChildren().addAll(titleLabel, spacer, closeButton);
        return titleBar;
    }
    
    /**
     * Создает основной контейнер окна
     */
    private static VBox createMainContainer(HBox titleBar, Parent content) {
        VBox root = new VBox();
        root.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
        root.getChildren().addAll(titleBar, content);
        return root;
    }
    
    /**
     * Создает и настраивает Stage
     */
    private static Stage createStage(Scene scene) {
        Stage stage = new Stage();
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setResizable(false);
        stage.setScene(scene);
        stage.initModality(Modality.APPLICATION_MODAL);
        return stage;
    }
    
    /**
     * Настраивает обработчики событий для перетаскивания и закрытия
     */
    private static void setupEventHandlers(HBox titleBar, Stage stage) {
        // Найдем кнопку закрытия в titleBar
        Button closeButton = (Button) titleBar.getChildren().get(2);
        closeButton.setOnAction(e -> stage.close());
        
        // Обработчики для перетаскивания окна
        final Delta dragDelta = new Delta();
        titleBar.setOnMousePressed(mouseEvent -> {
            dragDelta.x = stage.getX() - mouseEvent.getScreenX();
            dragDelta.y = stage.getY() - mouseEvent.getScreenY();
        });
        
        titleBar.setOnMouseDragged(mouseEvent -> {
            stage.setX(mouseEvent.getScreenX() + dragDelta.x);
            stage.setY(mouseEvent.getScreenY() + dragDelta.y);
        });
    }
    
    /**
     * Применяет темную тему к содержимому диалога
     */
    private static void applyDarkTheme(Parent content) {
        // Устанавливаем темный фон для основного контейнера
        content.setStyle("-fx-background-color: #121212;");
        
        // Применяем стили ко всем элементам
        applyDarkThemeToNode(content);
    }
    
    /**
     * Рекурсивно применяет темную тему ко всем узлам
     */
    private static void applyDarkThemeToNode(javafx.scene.Node node) {
        // Стилизация Label'ов
        if (node instanceof Label) {
            Label label = (Label) node;
            label.setTextFill(javafx.scene.paint.Color.WHITE);
        }
        
        // Стилизация TextField'ов
        else if (node instanceof TextField) {
            TextField textField = (TextField) node;
            textField.setStyle(textField.getStyle() + 
                "; -fx-background-color: #121212; -fx-text-fill: white; " +
                "-fx-background-radius: 7; -fx-border-radius: 7; " +
                "-fx-border-color: #444444; -fx-border-width: 1;");
        }
        
        // Стилизация Button'ов
        else if (node instanceof Button) {
            Button button = (Button) node;
            button.setStyle(button.getStyle() + 
                "; -fx-background-color: #1BB394; -fx-text-fill: white; " +
                "-fx-background-radius: 7; -fx-border-radius: 7;");
        }
        
        // Стилизация ComboBox'ов
        else if (node instanceof ComboBox) {
            ComboBox<?> comboBox = (ComboBox<?>) node;
            comboBox.setStyle(comboBox.getStyle() + 
                "; -fx-background-color: #121212; -fx-text-fill: white; " +
                "-fx-background-radius: 7; -fx-border-radius: 7; " +
                "-fx-border-color: #444444; -fx-border-width: 1;");
        }
        
        // Стилизация контейнеров
        else if (node instanceof javafx.scene.layout.Region) {
            javafx.scene.layout.Region region = (javafx.scene.layout.Region) node;
            // Делаем контейнеры прозрачными, сохраняя только основной фон
            if (!region.getStyle().contains("-fx-background-color: #121212")) {
                region.setStyle(region.getStyle() + "; -fx-background-color: transparent;");
            }
        }
        
        // Рекурсивно применяем ко всем дочерним элементам
        if (node instanceof Parent) {
            Parent parent = (Parent) node;
            for (javafx.scene.Node child : parent.getChildrenUnmodifiable()) {
                applyDarkThemeToNode(child);
            }
        }
    }
}