//src/main/java/com/alex/andreiev/bn/gridbot/modules/ControllerInitializationModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.canvas.Canvas;
import javafx.stage.Stage;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.StageStyle;

import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Модуль для инициализации UI контроллеров
 * Централизует логику настройки форматтеров, обработчиков и компонентов
 */
public class ControllerInitializationModule {

    /**
     * Инициализация CreateBotController
     */
    public static void initializeCreateBotController(
            TextField txtFldGridCount, TextField txtFldStartPrice, TextField txtFldEndPrice,
            TextField txtFldInvestment, TextField txtFldGeometricRatio, TextField txtFldBaseAmount,
            ComboBox<String> cbAssetPair, Canvas canvasGrid, HBox hBoxCanvas,
            Slider zoomSlider, List<PolymarketMarketRow> polymarketMarkets,
            Function<String, List<PolymarketMarketRow>> gammaOnlineSearch,
            Runnable inputChangeHandler,
            Runnable canvasHeightRecalculator, Consumer<Double> zoomFactorUpdater) {
        
        try {
            // Настройка форматтеров
            txtFldGridCount.setTextFormatter(CommonUtilsModule.getOnlyDigitsTextFormatter());
            txtFldStartPrice.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());
            txtFldEndPrice.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());
            txtFldInvestment.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());
            txtFldGeometricRatio.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());
            txtFldBaseAmount.setTextFormatter(CommonUtilsModule.getOnlyFloatsTextFormatter());

            // Настройка обработчиков полей
            setupCreateBotFieldHandlers(txtFldGridCount, txtFldInvestment, txtFldStartPrice, 
                txtFldEndPrice, txtFldGeometricRatio, txtFldBaseAmount, inputChangeHandler);

            // Настройка Canvas со скроллом
            CanvasScrollModule.setupCanvasWithScroll(canvasGrid, hBoxCanvas);

            // Добавляем слушатели изменений для графика
            setupCanvasListeners(txtFldGridCount, txtFldStartPrice, txtFldEndPrice, 
                txtFldInvestment, txtFldGeometricRatio, txtFldBaseAmount, 
                zoomSlider, canvasHeightRecalculator, inputChangeHandler, zoomFactorUpdater);

            // Настройка комбобокса поиска
            SearchComboBoxModule.setupSearchableMarketComboBox(cbAssetPair, polymarketMarkets, gammaOnlineSearch);

            // Настройка слайдера масштаба
            setupZoomSlider(zoomSlider);
            
            // Установка значений по умолчанию (Polymarket YES: доля 0–1)
            txtFldStartPrice.setText("0.35");
            txtFldEndPrice.setText("0.65");
            txtFldGridCount.setText("10");
            txtFldInvestment.setText("150");
            txtFldGeometricRatio.setText("1.035");
            txtFldBaseAmount.setText("18.38");
            
        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during CreateBot controller initialization: " + e.getMessage(), true);
        }
    }

    /**
     * Инициализация SettingsController
     */
    public static void initializeSettingsController(
            TextField txtFldBnApiKey, TextField txtFldBnSecretKey, 
            TextField txtFldBotPriceCheckTimeout, TextField txtFldOrderStatusCheckTimeout,
            Label helpBotTimeout, Label helpOrderTimeout) {
        
        try {
            // Настройка форматтеров
            txtFldBotPriceCheckTimeout.setTextFormatter(CommonUtilsModule.getOnlyDigitsTextFormatter());
            txtFldOrderStatusCheckTimeout.setTextFormatter(CommonUtilsModule.getOnlyDigitsTextFormatter());

            // Настройка подсказок
            setupSettingsHelpTooltips(helpBotTimeout, helpOrderTimeout, txtFldBnApiKey);

        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during Settings controller initialization: " + e.getMessage(), true);
        }
    }

    // === ПРИВАТНЫЕ МЕТОДЫ ===

    private static void setupCreateBotFieldHandlers(
            TextField txtFldGridCount, TextField txtFldInvestment, TextField txtFldStartPrice,
            TextField txtFldEndPrice, TextField txtFldGeometricRatio, TextField txtFldBaseAmount,
            Runnable inputChangeHandler) {
        
        // Обработчик для минимального количества сеток
        txtFldGridCount.focusedProperty().addListener((o, oldValue, newValue) -> {
            if (!newValue) {
                try {
                    var gridCount = Integer.parseInt(txtFldGridCount.getText());
                    if (gridCount < 2) {
                        txtFldGridCount.setText("2");
                    }
                } catch (NumberFormatException e) {
                    txtFldGridCount.setText("2");
                }
            }
        });

        // Слушатели изменений
        txtFldInvestment.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
        txtFldGridCount.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
        txtFldStartPrice.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
        txtFldEndPrice.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
        txtFldGeometricRatio.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
        txtFldBaseAmount.textProperty().addListener((o, oldValue, newValue) -> inputChangeHandler.run());
    }

    private static void setupCanvasListeners(
            TextField txtFldGridCount, TextField txtFldStartPrice, TextField txtFldEndPrice,
            TextField txtFldInvestment, TextField txtFldGeometricRatio, TextField txtFldBaseAmount,
            Slider zoomSlider, Runnable canvasHeightRecalculator, Runnable inputChangeHandler,
            Consumer<Double> zoomFactorUpdater) {
        
        // Слушатели для пересчета высоты canvas
        txtFldGridCount.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());
        txtFldStartPrice.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());
        txtFldEndPrice.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());
        txtFldInvestment.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());
        txtFldGeometricRatio.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());
        txtFldBaseAmount.textProperty().addListener((o, old, newVal) -> canvasHeightRecalculator.run());

        // 📌 ПОЛНОСТЬЮ НЕЗАВИСИМЫЙ обработчик изменения масштаба
        zoomSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            double newZoomFactor = newVal.doubleValue();
            // Уведомляем контроллер о новом значении зума
            zoomFactorUpdater.accept(newZoomFactor);
            // Запускаем пересчеты
            canvasHeightRecalculator.run();
            inputChangeHandler.run();
        });
    }

    private static void setupZoomSlider(Slider zoomSlider) {
        final boolean[] isDraggingZoom = {false};
        final double[] lastMouseX = {0};

        zoomSlider.setOnMousePressed(event -> {
            isDraggingZoom[0] = true;
            lastMouseX[0] = event.getSceneX();
            event.consume();
        });

        zoomSlider.setOnMouseDragged(event -> {
            if (isDraggingZoom[0]) {
                double deltaX = event.getSceneX() - lastMouseX[0];
                double sensitivity = 0.01;
                double newValue = zoomSlider.getValue() + (deltaX * sensitivity);
                
                newValue = Math.max(zoomSlider.getMin(), Math.min(zoomSlider.getMax(), newValue));
                zoomSlider.setValue(newValue);
                
                lastMouseX[0] = event.getSceneX();
                event.consume();
            }
        });

        zoomSlider.setOnMouseReleased(event -> {
            isDraggingZoom[0] = false;
            event.consume();
        });
    }

    private static void setupSettingsHelpTooltips(Label helpBotTimeout, Label helpOrderTimeout, TextField txtFldBnApiKey) {
        // Настройка подсказки для BOT_PRICE_CHECK_TIMEOUT
        helpBotTimeout.setText("?");
        helpBotTimeout.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");
        
        String botHelpText = 
            "BOT_PRICE_CHECK_TIMEOUT is the time interval (in milliseconds) after which the bot refreshes the midpoint price from Polymarket CLOB. " +
            "The smaller this value, the more often the bot receives price updates, but it also increases API load. " +
            "A value of 4500 ms means that the bot will request the price every 4.5 seconds.";
        
        Tooltip botTooltip = new Tooltip(botHelpText);
        botTooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpBotTimeout, botTooltip);
        
        helpBotTimeout.setOnMouseClicked(event -> {
            showHelpDialog("Bot Price Check Timeout", botHelpText, txtFldBnApiKey);
        });
        
        // Настройка подсказки для ORDER_STATUS_CHECK_TIMEOUT
        helpOrderTimeout.setText("?");
        helpOrderTimeout.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");
        
        String orderHelpText = 
            "ORDER_STATUS_CHECK_TIMEOUT is the time interval (in milliseconds) after which the bot checks the status of orders placed on the exchange. " +
            "The smaller this value, the faster the bot learns about changes in the order status (for example, about their execution), " +
            "but again the load on the API increases. The value 4500 ms means checking every 4.5 seconds.";
        
        Tooltip orderTooltip = new Tooltip(orderHelpText);
        orderTooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpOrderTimeout, orderTooltip);
        
        helpOrderTimeout.setOnMouseClicked(event -> {
            showHelpDialog("Order Status Check Timeout", orderHelpText, txtFldBnApiKey);
        });
    }

    private static void showHelpDialog(String title, String content, TextField referenceField) {
        // Создаем сцену для диалога
        VBox dialogRoot = new VBox(10);
        dialogRoot.setPadding(new Insets(15));
        dialogRoot.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
        dialogRoot.setPrefWidth(400);
        
        // Заголовок
        Label titleLabel = new Label(title);
        titleLabel.setTextFill(Color.web("#1BB394"));
        titleLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 14));
        
        // Содержимое
        Label contentLabel = new Label(content);
        contentLabel.setTextFill(Color.WHITE);
        contentLabel.setWrapText(true);
        contentLabel.setMaxWidth(370);
        contentLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
        
        // Кнопка закрытия
        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter';");
        
        // Выравнивание кнопки по центру
        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(closeButton);
        
        // Добавляем компоненты в корневой контейнер
        dialogRoot.getChildren().addAll(titleLabel, contentLabel, buttonBox);
        
        // Создаем новое диалоговое окно
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.UNDECORATED);
        dialogStage.setResizable(false);
        
        // Создаем сцену
        Scene scene = new Scene(dialogRoot);
        dialogStage.setScene(scene);
        
        // Получаем родительское окно
        Stage parentStage = (Stage) referenceField.getScene().getWindow();
        
        // Обработчик кнопки закрытия
        closeButton.setOnAction(e -> dialogStage.close());
        
        // Показываем и центрируем диалог
        dialogStage.show();
        
        double centerX = parentStage.getX() + (parentStage.getWidth() / 2);
        double centerY = parentStage.getY() + (parentStage.getHeight() / 2);
        
        dialogStage.setX(centerX - (dialogStage.getWidth() / 2));
        dialogStage.setY(centerY - (dialogStage.getHeight() / 2));
    }
}