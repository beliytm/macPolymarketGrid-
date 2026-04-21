//src/main/java/com/alex/andreiev/bn/gridbot/modules/BotCreationModule.java
// 📌 Дополняем существующий модуль недостающей бизнес-логикой
package modules;

import com.alex.andreiev.bn.gridbot.BNGridBot;
import com.alex.andreiev.bn.gridbot.controller.CreateBotController;
import com.alex.andreiev.bn.gridbot.core.BaseModule;
import com.alex.andreiev.bn.gridbot.core.Utils;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import com.alex.andreiev.bn.gridbot.service.GridBotService;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderType;
import modules.ModelDbModule.GridBotDb;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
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

import java.io.IOException;
import java.util.Collections;
import java.util.function.Consumer;

/**
 * Модуль управления созданием ботов
 * Отвечает за UI и логику создания новых торговых ботов
 */
public class BotCreationModule extends BaseModule {
    
    private ConnectionManagerModule connectionManager;
    private Consumer<modules.ModelDbModule.GridBotDb> onBotCreatedCallback;
    
    public BotCreationModule() {
        super("BotCreation");
    }
    
    @Override
    public void initialize() throws Exception {
        Utils.log("Инициализация модуля создания ботов...");
        isInitialized = true;
        Utils.log("Модуль создания ботов инициализирован");
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"ConnectionManager", "Notification"};
    }
    
    @Override
    public int getLoadPriority() {
        return 130; // После ConnectionManager
    }
    
    // ===== НОВЫЕ СТАТИЧЕСКИЕ МЕТОДЫ БИЗНЕС-ЛОГИКИ =====
    
    /**
     * Валидация данных для создания бота - НОВЫЙ МЕТОД
     */
    public static void validateBotCreationData(Symbol symbol, Double startPrice, Double endPrice,
                                             Double investmentSum, Integer gridCount,
                                             Double geometricRatio, Double baseAmount, boolean linearGrid,
                                             boolean uniformInvestment) {
        if (symbol == null) {
            throw new RuntimeException("Please select the asset pair");
        }
        
        if (!symbol.getOrderTypes().contains(OrderType.LIMIT_MAKER)
            && !symbol.getOrderTypes().contains(OrderType.LIMIT)) {
            throw new RuntimeException("There is no LIMIT order type for the selected market.");
        }
        
        if (linearGrid) {
            FieldValidationModule.validateLinearGridSettings(startPrice, endPrice,
                investmentSum, gridCount, baseAmount, uniformInvestment, symbol);
        } else {
            FieldValidationModule.validateGeometricGridSettings(startPrice, endPrice,
                investmentSum, gridCount, geometricRatio, baseAmount, uniformInvestment, symbol);
        }

        TradingUtilsModule.checkGridOrder(startPrice, gridCount, investmentSum, symbol);
    }

    public static void validatePolymarketBotCreationData(PolymarketMarketRow market, Double startPrice,
            Double endPrice, Double investmentSum, Integer gridCount,
            Double geometricRatio, Double baseAmount, boolean linearGrid, boolean uniformInvestment) {
        if (market == null) {
            throw new RuntimeException("Please select a Polymarket market");
        }
        var symbol = PolymarketSymbolFactory.forTickSize(market.getTickSize());
        validateBotCreationData(symbol, startPrice, endPrice, investmentSum, gridCount, geometricRatio, baseAmount,
            linearGrid, uniformInvestment);
    }

    public static GridBotDb createPolymarketBotWithValidation(GridBotService gridBotService,
            PolymarketMarketRow market, Double startPrice, Double endPrice, Double investmentSum,
            Integer gridCount, boolean linearGrid, boolean uniformInvestment, Double geometricRatio, Double baseAmount)
            throws InterruptedException {
        validatePolymarketBotCreationData(market, startPrice, endPrice, investmentSum,
            gridCount, geometricRatio, baseAmount, linearGrid, uniformInvestment);
        return gridBotService.createPolymarketBot(market, startPrice, endPrice, investmentSum,
            gridCount, linearGrid, uniformInvestment, geometricRatio, baseAmount);
    }
    
    /**
     * Создание бота с валидацией - НОВЫЙ МЕТОД
     */
    public static GridBotDb createBotWithValidation(GridBotService gridBotService, Symbol symbol,
                                                   Double startPrice, Double endPrice,
                                                   Double investmentSum, Integer gridCount,
                                                   boolean linearGrid, boolean uniformInvestment,
                                                   Double geometricRatio, Double baseAmount)
                                                   throws InterruptedException {
        validateBotCreationData(symbol, startPrice, endPrice, investmentSum,
                               gridCount, geometricRatio, baseAmount, linearGrid, uniformInvestment);

        return gridBotService.createBot(symbol, startPrice, endPrice, investmentSum,
                                       gridCount, linearGrid, uniformInvestment, geometricRatio, baseAmount);
    }
    
    /**
     * Статический метод для показа диалога из MainController - НОВЫЙ МЕТОД
     */
    public static void showCreateBotDialog(ConnectionManagerModule connectionManager, 
                                         Consumer<GridBotDb> onBotCreated) {
        try {
            // Проверяем подключение
            if (connectionManager == null || !connectionManager.isConnected()
                || connectionManager.getGridBotService() == null) {
                Platform.runLater(() -> 
                    new Alert(Alert.AlertType.ERROR, "Please connect to Polymarket first").showAndWait());
                return;
            }
            
            Platform.runLater(() -> {
                try {
                    var fxmlLoader = new FXMLLoader(BNGridBot.class.getResource("createBot.fxml"));
                    var markets = connectionManager.getPolymarketMarkets();
                    if (markets == null) {
                        markets = Collections.emptyList();
                    }
                    var controller = new CreateBotController(markets, connectionManager.getGridBotService(),
                        connectionManager::searchPolymarketMarkets);
                    fxmlLoader.setController(controller);
                    Parent content = fxmlLoader.load();
                    
                    // Создаем стилизованное окно
                    var dialogStage = createStyledDialog(content, "Create a grid bot");
                    
                    // Показываем диалог и обрабатываем результат
                    dialogStage.showAndWait();
                    
                    // Проверяем результат создания бота
                    if (controller.getCreatedGridBotDb() != null) {
                        onBotCreated.accept(controller.getCreatedGridBotDb());
                        NotificationModule.handleInfo("Bot created successfully with ID: " + 
                            controller.getCreatedGridBotDb().getId());
                    }
                    
                } catch (Exception e) {
                    Utils.logError("Ошибка создания диалога бота: " + e.getMessage());
                    NotificationModule.handleError("Error creating bot dialog: " + e.getMessage(), true);
                }
            });
            
        } catch (Exception e) {
            NotificationModule.handleError("Error opening create bot dialog: " + e.getMessage(), true);
        }
    }
    
    // ===== КОНЕЦ НОВЫХ МЕТОДОВ =====
    
    /**
     * Устанавливает менеджер подключений
     */
    public void setConnectionManager(ConnectionManagerModule connectionManager) {
        this.connectionManager = connectionManager;
    }
    
    /**
     * Устанавливает callback для уведомления о создании бота
     */
    public void setOnBotCreatedCallback(Consumer<modules.ModelDbModule.GridBotDb> callback) {
        this.onBotCreatedCallback = callback;
    }
    
    /**
     * Главный метод создания бота - замена для onCreateBotClick() из MainController
     */
    public void showCreateBotDialog() {
        Platform.runLater(() -> {
            try {
                // Проверяем подключение
                if (connectionManager == null || !connectionManager.isConnected()
                    || connectionManager.getGridBotService() == null) {
                    new Alert(Alert.AlertType.ERROR, "Please connect to Polymarket first").showAndWait();
                    return;
                }
                
                createAndShowBotDialog();
                
            } catch (Exception e) {
                Utils.logError("Ошибка создания диалога бота: " + e.getMessage());
                NotificationModule.handleError("Error creating bot dialog: " + e.getMessage(), true);
            }
        });
    }
    
    /**
     * Создание и отображение диалога создания бота
     */
    private void createAndShowBotDialog() throws IOException {
        var fxmlLoader = new FXMLLoader(BNGridBot.class.getResource("createBot.fxml"));
        
        var markets = connectionManager.getPolymarketMarkets();
        if (markets == null) {
            markets = Collections.emptyList();
        }
        var controller = new CreateBotController(markets, connectionManager.getGridBotService(),
            connectionManager::searchPolymarketMarkets);
        fxmlLoader.setController(controller);
        Parent content = fxmlLoader.load();
        
        // Создаем стилизованное окно
        var dialogStage = createStyledDialog(content, "Create a grid bot");
        
        // Показываем диалог и обрабатываем результат
        dialogStage.showAndWait();
        
        // Проверяем результат создания бота
        if (controller.getCreatedGridBotDb() != null) {
            handleBotCreated(controller.getCreatedGridBotDb());
        }
    }
    
    /**
     * Создание стилизованного диалогового окна
     */
    private static Stage createStyledDialog(Parent content, String title) {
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
        addDialogStyles(scene);
        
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
    private static HBox createTitleBar(String title) {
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
    private static void styleDialogContent(Parent content) {
        // Стилизуем Labels (мелкая подпись срока — отдельный цвет)
        for (Node node : content.lookupAll("Label")) {
            if (node instanceof Label label) {
                if ("lbMarketSchedule".equals(label.getId())) {
                    label.setTextFill(javafx.scene.paint.Color.web("#9a9a9a"));
                } else {
                    label.setTextFill(javafx.scene.paint.Color.WHITE);
                }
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
        
        // Стилизуем ComboBox
        for (Node node : content.lookupAll("ComboBox")) {
            if (node instanceof ComboBox) {
                ComboBox<?> comboBox = (ComboBox<?>) node;
                comboBox.setStyle("-fx-background-color: #222222; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7; " +
                    "-fx-border-color: #444444; -fx-border-width: 1;");
                
                if (comboBox.isEditable() && comboBox.getEditor() != null) {
                    comboBox.getEditor().setStyle("-fx-background-color: #222222; -fx-text-fill: white; " +
                        "-fx-background-radius: 7; -fx-border-radius: 7; " +
                        "-fx-border-color: #444444; -fx-border-width: 1;");
                }
            }
        }
        
        // Стилизуем Buttons
        for (Node node : content.lookupAll("Button")) {
            if (node instanceof Button) {
                Button button = (Button) node;
                if (button.getId() != null
                    && (button.getId().equals("btnOk") || button.getId().equals("btnCancel"))) {
                    button.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; "
                        + "-fx-background-radius: 7; -fx-border-radius: 7;");
                } else {
                    button.setStyle("-fx-background-color: #2a2a2a; -fx-text-fill: white; "
                        + "-fx-background-radius: 5; -fx-border-radius: 5; -fx-border-color: #555555; "
                        + "-fx-cursor: hand;");
                }
            }
        }
    }
    
    /**
     * Добавление стилей для диалога
     */
    private static void addDialogStyles(Scene scene) {
        String searchFieldStyle = 
            ".combo-box-popup .list-view { " +
            "-fx-background-color: #222222; " +
            "-fx-border-color: #444444; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 7; " +
            "}" +
            ".combo-box-popup .list-cell { " +
            "-fx-background-color: #222222; " +
            "-fx-text-fill: white; " +
            "}" +
            ".combo-box-popup .list-cell:hover { " +
            "-fx-background-color: #1BB394; " +
            "}";
        
        scene.getStylesheets().add("data:text/css," + searchFieldStyle.replace(" ", "%20"));
    }
    
    /**
     * Настройка перетаскивания окна
     */
    private static void setupWindowDragging(HBox titleBar, Stage stage) {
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
     * Обработка успешного создания бота
     */
    private void handleBotCreated(modules.ModelDbModule.GridBotDb createdBot) {
        Utils.log("Бот успешно создан с ID: " + createdBot.getId());
        
        // Уведомляем через callback
        if (onBotCreatedCallback != null) {
            onBotCreatedCallback.accept(createdBot);
        }
        
        NotificationModule.handleInfo("Bot created successfully with ID: " + createdBot.getId());
    }
    
    /**
     * Вспомогательный класс для перетаскивания окна
     */
    private static class Delta {
        double x, y;
    }
    
    @Override
    public void shutdown() throws Exception {
        Utils.log("Завершение работы модуля создания ботов...");
        super.shutdown();
    }
}