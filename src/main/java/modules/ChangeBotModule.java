//src/main/java/com/alex/andreiev/bn/gridbot/modules/ChangeBotModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import java.math.RoundingMode;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import modules.FieldValidationModule;
import modules.ParseExceptionModule;
import modules.SymbolModule.Symbol;
import modules.ViewModule.GridBotVw;
import com.alex.andreiev.bn.gridbot.service.GridBotService;
import modules.NotificationModule;
import modules.CommonUtilsModule;
import modules.ComponentUtilsModule;
import static modules.MathUtilsModule.getDecimal;
import modules.TradingUtilsModule;

public class ChangeBotModule {
    
    private static class Delta { 
        double x, y; 
    }
    
    private GridBotService gridBotService;
    private GridBotVw bot;
    private Symbol symbol;
    private boolean isApplied = false;
    private double investmentSum;
    private Stage dialogStage;
    
    @FXML private TextField txtFldInvestment;
    @FXML private Label lbInvestmentAsset;
    @FXML private Label lbOrderPrice;
    @FXML private Label lbError;
    
    public static void showChangeBotDialog(GridBotVw bot, Symbol symbol, 
                                          GridBotService gridBotService,
                                          Consumer<GridBotVw> onBotChangedCallback) {
        try {
            var module = new ChangeBotModule();
            module.gridBotService = gridBotService;
            module.bot = bot;
            module.symbol = symbol;
            
            var fxmlLoader = new FXMLLoader(com.alex.andreiev.bn.gridbot.BNGridBot.class.getResource("changeBot.fxml"));
            fxmlLoader.setController(module);
            Parent content = fxmlLoader.load();
            
            // Создаем заголовочную панель
            HBox titleBar = createTitleBar();
            
            // Применяем стили к содержимому
            applyContentStyles(content);
            
            // Создаем основную структуру окна
            VBox root = createMainContainer(titleBar, content);
            
            // Создаем и настраиваем сцену и окно
            var scene = new Scene(root);
            module.dialogStage = createStage(scene);
            
            // Настраиваем обработчики событий
            setupEventHandlers(titleBar, module.dialogStage, root);
            
            module.dialogStage.showAndWait();
            
            if (module.isApplied && onBotChangedCallback != null) {
                bot.setInvestmentSum(module.investmentSum);
                onBotChangedCallback.accept(bot);
            }
            
        } catch (Exception e) {
            NotificationModule.handleError("Error opening change bot dialog: " + e.getMessage(), true);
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
        
        Label titleLabel = new Label("Change grid bot");
        titleLabel.setTextFill(Color.web("#1BB394"));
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
                ((Label) node).setTextFill(Color.WHITE);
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
    
    public void initialize() {
        try {
            setFormatters();
            setHandlers();
            lbInvestmentAsset.setText(symbol.getQuoteAsset());
            txtFldInvestment.setText(String.valueOf(bot.getInvestmentSum()));
        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during Change bot controller initialization: " + e.getMessage(), true);
        }
    }
    
    private void setFormatters() {
        txtFldInvestment.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());
    }
    
    private void setHandlers() {
        txtFldInvestment.textProperty().addListener((o, oldValue, newValue) -> handleInputTradeChange());
    }
    
    private void handleInputTradeChange() {
        try {
            var investmentSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
            var gridCount = bot.getGridsCount();
            var startPrice = bot.getStartPrice();
            var endPrice = bot.getEndPrice();

            updatePerOrderLabel(investmentSum, gridCount, startPrice, endPrice);
            TradingUtilsModule.checkGridOrder(startPrice, gridCount, investmentSum, symbol);
            lbError.setText("");
        } catch (ParseExceptionModule ignored) {
        } catch (RuntimeException ex) {
            lbError.setText(ex.getMessage());
        }
    }
    
    private void updatePerOrderLabel(Double investmentSum, Integer gridCount, Double startPrice, Double endPrice) {
        if (investmentSum == null || gridCount == null || investmentSum <= 0 || gridCount < 2 || symbol == null) {
            lbOrderPrice.setText("");
            return;
        }

        try {
            var orderPrice = getDecimal(investmentSum).divide(getDecimal(gridCount + 1),
                symbol.getQuotePrecision(), RoundingMode.HALF_DOWN);
            var startPriceAdj = TradingUtilsModule.adjustOrderPrice(symbol, startPrice);
            TradingUtilsModule.adjustOrderPrice(symbol, endPrice);

            var tmpQuantityStart = orderPrice
                .divide(startPriceAdj, symbol.getQuotePrecision(), RoundingMode.HALF_DOWN);
            TradingUtilsModule.adjustOrderQuantity(symbol, tmpQuantityStart.doubleValue());

            var tmpQuantityEnd = orderPrice
                .divide(startPriceAdj, symbol.getQuotePrecision(), RoundingMode.HALF_DOWN);
            tmpQuantityEnd = TradingUtilsModule.adjustOrderQuantity(symbol, tmpQuantityEnd.doubleValue());
            orderPrice = tmpQuantityEnd.multiply(startPriceAdj);

            var baseAsset = symbol.getQuoteAsset();
            lbOrderPrice.setText(String.format("%s %s per order",
                orderPrice.stripTrailingZeros().toPlainString(), baseAsset));
        } catch (RuntimeException e) {
            NotificationModule.handleError(e.getMessage(), false);
        }
    }
    
    @FXML
    protected void onOkClick() {
        try {
            fieldCheck();
            var invSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
            gridBotService.changeBotInvestmentSum(bot.getId(), invSum);
            this.investmentSum = invSum;
            isApplied = true;
            closeWindow();
        } catch (RuntimeException | InterruptedException e) {
            NotificationModule.handleError(e.getMessage(), true);
        }
    }
    
    private void fieldCheck() {
        var investmentSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
        FieldValidationModule.validateChangeBotFields(investmentSum, symbol, 
            bot.getStartPrice(), bot.getGridsCount());
    }
    
    @FXML
    protected void onCloseClick() {
        closeWindow();
    }
    
    private void closeWindow() {
        if (dialogStage != null) {
            dialogStage.close();
        }
    }
}