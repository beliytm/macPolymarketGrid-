//src/main/java/com/alex/andreiev/bn/gridbot/modules/BotManagementModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import com.alex.andreiev.bn.gridbot.core.Utils;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import modules.ChangeBotModule;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.util.function.Consumer;

import org.mapstruct.factory.Mappers;

/**
 * Модуль управления ботами
 * Отвечает за остановку, изменение и удаление ботов
 */
public class BotManagementModule extends BaseModule {
    
    private ConnectionManagerModule connectionManager;
    private Consumer<modules.ViewModule.GridBotVw> onBotStoppedCallback;
    private Consumer<modules.ViewModule.GridBotVw> onBotDeletedCallback;
    private Consumer<modules.ViewModule.GridBotVw> onBotChangedCallback;
    
    public BotManagementModule() {
        super("BotManagement");
    }
    
    @Override
    public void initialize() throws Exception {
        Utils.log("Инициализация модуля управления ботами...");
        isInitialized = true;
        Utils.log("Модуль управления ботами инициализирован");
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"ConnectionManager", "Notification", "ComponentUtils"};
    }
    
    @Override
    public int getLoadPriority() {
        return 135; // После BotCreation
    }
    
    /**
     * Устанавливает менеджер подключений
     */
    public void setConnectionManager(ConnectionManagerModule connectionManager) {
        this.connectionManager = connectionManager;
    }
    
    /**
     * Устанавливает callback для уведомления об остановке бота
     */
    public void setOnBotStoppedCallback(Consumer<modules.ViewModule.GridBotVw> callback) {
        this.onBotStoppedCallback = callback;
    }
    
    /**
     * Устанавливает callback для уведомления об удалении бота
     */
    public void setOnBotDeletedCallback(Consumer<modules.ViewModule.GridBotVw> callback) {
        this.onBotDeletedCallback = callback;
    }
    
    /**
     * Устанавливает callback для уведомления об изменении бота
     */
    public void setOnBotChangedCallback(Consumer<modules.ViewModule.GridBotVw> callback) {
        this.onBotChangedCallback = callback;
    }
    
    /**
     * Остановка активного бота - замена для onActiveBotStop() из MainController
     */
    public void stopActiveBot(modules.ViewModule.GridBotVw selectedBot) {
        if (selectedBot == null) {
            NotificationModule.handleWarning("Пожалуйста, выберите бота для остановки", true);
            return;
        }
        
        Platform.runLater(() -> {
            try {
                var dialog = ComponentUtilsModule.getConfirmationDialog(String.format(
                    "Do you really want to stop the bot with id = %d for trading pair %s? " +
                    "All created orders will be canceled.",
                    selectedBot.getId(), selectedBot.getTradingPair()));

                if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    stopBotInBackground(selectedBot);
                }
                
            } catch (Exception e) {
                Utils.logError("Ошибка остановки бота: " + e.getMessage());
                NotificationModule.handleError("Error stopping bot: " + e.getMessage(), true);
            }
        });
    }
    
    /**
     * Изменение активного бота - замена для onChangeActiveBot() из MainController
     */
    public void changeActiveBot(modules.ViewModule.GridBotVw selectedBot, 
                               modules.SymbolModule.Symbol currentSymbol) {
        if (selectedBot == null) {
            NotificationModule.handleWarning("Пожалуйста, выберите бота для изменения", true);
            return;
        }
        
        if (selectedBot.getIsDisabled()) {
            NotificationModule.handleWarning("Невозможно изменить остановленного бота", true);
            return;
        }
        
        if (connectionManager == null || !connectionManager.isConnected()) {
            NotificationModule.handleWarning("Please connect to Polymarket first", true);
            return;
        }
        
        Platform.runLater(() -> {
            try {
                showChangeBotDialog(selectedBot, currentSymbol);
            } catch (Exception e) {
                Utils.logError("Ошибка изменения бота: " + e.getMessage());
                NotificationModule.handleError("Error changing bot: " + e.getMessage(), true);
            }
        });
    }
    
    /**
     * Удаление остановленного бота - замена для onStoppedBotDelete() из MainController
     */
    public void deleteStoppedBot(modules.ViewModule.GridBotVw selectedBot) {
        if (selectedBot == null) {
            NotificationModule.handleWarning("Пожалуйста, выберите бота для удаления", true);
            return;
        }
        
        Platform.runLater(() -> {
            try {
                var dialog = ComponentUtilsModule.getConfirmationDialog(String.format(
                    "Do you really want to DELETE the bot with id = %d for trading pair %s? " +
                    "All the history of this bot will be deleted.",
                    selectedBot.getId(), selectedBot.getTradingPair()));

                if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    deleteBotInBackground(selectedBot);
                }
                
            } catch (Exception e) {
                Utils.logError("Ошибка удаления бота: " + e.getMessage());
                NotificationModule.handleError("Error deleting bot: " + e.getMessage(), true);
            }
        });
    }
    
/**
     * Остановка бота в фоновом потоке
     */
    private void stopBotInBackground(modules.ViewModule.GridBotVw selectedBot) {
        new Thread(() -> {
            try {
                var dbBot = connectionManager.getGridBotService().stopBot(selectedBot.getId());
                var mapper = Mappers.getMapper(modules.ModelMapperModule.class);
                var stoppedBot = mapper.convertGridBotDbToGridBotView(dbBot);
                
                Platform.runLater(() -> {
                    if (onBotStoppedCallback != null) {
                        onBotStoppedCallback.accept(stoppedBot);
                    }
                    NotificationModule.handleInfo("Bot with id = " + selectedBot.getId() + " has been stopped");
                });
                
            } catch (RuntimeException | InterruptedException e) {
                Platform.runLater(() -> {
                    NotificationModule.handleError("Error stopping bot: " + e.getMessage(), true);
                });
            }
        }).start();
    }
    
    /**
     * Удаление бота в фоновом потоке
     */
    private void deleteBotInBackground(modules.ViewModule.GridBotVw selectedBot) {
        new Thread(() -> {
            try {
                connectionManager.getGridBotService().deleteBot(selectedBot.getId());
                
                Platform.runLater(() -> {
                    if (onBotDeletedCallback != null) {
                        onBotDeletedCallback.accept(selectedBot);
                    }
                    NotificationModule.handleInfo("Bot with id = " + selectedBot.getId() + " has been deleted");
                });
                
            } catch (RuntimeException | InterruptedException e) {
                Platform.runLater(() -> {
                    NotificationModule.handleError("Error deleting bot: " + e.getMessage(), true);
                });
            }
        }).start();
    }
    
    /**
     * Показ диалога изменения бота
     */
    private void showChangeBotDialog(modules.ViewModule.GridBotVw selectedBot, 
                                modules.SymbolModule.Symbol currentSymbol) {
        // 📌 Используем новый модульный подход
        ChangeBotModule.showChangeBotDialog(selectedBot, currentSymbol, 
            connectionManager.getGridBotService(), changedBot -> {
                if (onBotChangedCallback != null) {
                    onBotChangedCallback.accept(changedBot);
                }
                NotificationModule.handleInfo("Investment sum successfully changed to " + changedBot.getInvestmentSum());
            });
    }
    
    /**
     * Создание стилизованного диалогового окна
     */
    private Stage createStyledDialog(Parent content, String title) {
        // Создаем заголовок окна
        HBox titleBar = createTitleBar(title);
        
        // Стилизуем содержимое
        styleDialogContent(content);
        
        // Создаем основной контейнер
        VBox root = new VBox();
        root.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
        root.getChildren().addAll(titleBar, content);
        
        // Создаем сцену и окно
        var scene = new Scene(root);
        var stage = new Stage();
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setResizable(false);
        stage.setScene(scene);
        stage.initModality(Modality.APPLICATION_MODAL);
        
        // Настраиваем перетаскивание окна
        setupWindowDragging(titleBar, stage);
        
        // Настраиваем кнопку закрытия
        Button closeButton = (Button) titleBar.getChildren().get(2);
        closeButton.setOnAction(e -> stage.close());
        
        return stage;
    }
    
    /**
     * Создание панели заголовка
     */
    private HBox createTitleBar(String title) {
        HBox titleBar = new HBox();
        titleBar.setStyle("-fx-background-color: #121212; -fx-padding: 5 10 5 10;");
        titleBar.setPrefHeight(30);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        
        Label titleLabel = new Label(title);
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
     * Стилизация содержимого диалога
     */
    private void styleDialogContent(Parent content) {
        // Стилизуем Labels
        for (Node node : content.lookupAll("Label")) {
            if (node instanceof Label) {
                ((Label) node).setTextFill(javafx.scene.paint.Color.WHITE);
            }
        }
        
        // Стилизуем TextFields
        for (Node node : content.lookupAll("TextField")) {
            if (node instanceof TextField) {
                TextField textField = (TextField) node;
                textField.setStyle(textField.getStyle() + 
                    "; -fx-background-color: #222222; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7; " +
                    "-fx-border-color: #444444; -fx-border-width: 1;");
            }
        }
        
        // Стилизуем Buttons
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
     * Настройка перетаскивания окна
     */
    private void setupWindowDragging(HBox titleBar, Stage stage) {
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
     * Обработка успешного изменения бота
     */
    private void handleBotChanged(modules.ViewModule.GridBotVw selectedBot, double newInvestmentSum) {
        selectedBot.setInvestmentSum(newInvestmentSum);
        
        if (onBotChangedCallback != null) {
            onBotChangedCallback.accept(selectedBot);
        }
        
        NotificationModule.handleInfo("Инвестиционная сумма успешно изменена на " + newInvestmentSum);
    }
    
    /**
     * Вспомогательный класс для перетаскивания окна
     */
    private static class Delta {
        double x, y;
    }
    
    @Override
    public void shutdown() throws Exception {
        Utils.log("Завершение работы модуля управления ботами...");
        super.shutdown();
    }
}