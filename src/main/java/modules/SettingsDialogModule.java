//src/main/java/com/alex/andreiev/bn/gridbot/modules/SettingsDialogModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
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
import com.alex.andreiev.bn.gridbot.controller.SettingsController;

/**
 * Модуль для управления диалогом настроек
 * Обрабатывает создание, стилизацию и отображение окна настроек
 */
public class SettingsDialogModule {
    
    private static class Delta { 
        double x, y; 
    }
    
    /**
     * Показывает диалог настроек
     * @param appConfigurationService сервис конфигурации для передачи в контроллер
     */
    public static void showSettingsDialog(AppConfigurationServiceModule appConfigurationService,
                                          ConnectionManagerModule connectionManager) {
        try {
            var fxmlLoader = new FXMLLoader(BNGridBot.class.getResource("settings.fxml"));
            var controller = new SettingsController(appConfigurationService, connectionManager);
            fxmlLoader.setController(controller);
            Parent content = fxmlLoader.load();
            
            // Создаем заголовочную панель
            HBox titleBar = createTitleBar();
            
            // Применяем стили к содержимому
            applyContentStyles(content);
            
            // Создаем основную структуру окна
            VBox root = createMainContainer(titleBar, content);
            
            // Создаем и настраиваем сцену и окно
            var scene = new Scene(root);
            Stage stage = createStage(scene);
            
            // Настраиваем обработчики событий
            setupEventHandlers(titleBar, stage, root);
            
            stage.showAndWait();
            
        } catch (Exception e) {
            NotificationModule.handleError("Error during Setting window initializing: " + e.getMessage(), true);
        }
    }
    
    /**
     * Создает заголовочную панель с кнопкой закрытия
     */
    private static HBox createTitleBar() {
        HBox titleBar = new HBox();
        titleBar.setStyle("-fx-background-color: #121212; -fx-padding: 5 10 5 10;");
        titleBar.setPrefHeight(30);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        
        Label titleLabel = new Label("Grid bot settings");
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
     * Применяет стили к содержимому формы
     */
    private static void applyContentStyles(Parent content) {
        // Стилизация Label'ов
        for (Node node : content.lookupAll("Label")) {
            if (node instanceof Label) {
                ((Label) node).setTextFill(javafx.scene.paint.Color.WHITE);
            }
        }
        
        // Стилизация TextField'ов
        for (Node node : content.lookupAll("TextField")) {
            if (node instanceof TextField) {
                TextField textField = (TextField) node;
                textField.setStyle(textField.getStyle() + 
                    "; -fx-background-color: #121212; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7; " +
                    "-fx-border-color: #444444; -fx-border-width: 1;");
            }
        }

        for (Node node : content.lookupAll("ChoiceBox")) {
            if (node instanceof ChoiceBox<?> cb) {
                cb.setStyle(cb.getStyle()
                    + "; -fx-background-color: #121212; -fx-text-fill: white; "
                    + "-fx-background-radius: 7; -fx-border-radius: 7; "
                    + "-fx-border-color: #444444; -fx-border-width: 1;");
            }
        }
        
        // Стилизация Button'ов
        for (Node node : content.lookupAll("Button")) {
            if (node instanceof Button) {
                Button button = (Button) node;
                button.setStyle(button.getStyle() + 
                    "; -fx-background-color: #1BB394; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7;");
            }
        }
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
    private static void setupEventHandlers(HBox titleBar, Stage stage, VBox root) {
        // Найдем кнопку закрытия в titleBar
        Button closeButton = (Button) titleBar.getChildren().get(2); // Третий элемент - кнопка закрытия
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
}