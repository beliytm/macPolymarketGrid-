//src/main/java/com/alex/andreiev/bn/gridbot/modules/ComponentUtilsModule.java
package modules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.ArrayList;
import java.math.MathContext;

import modules.ParseExceptionModule;
import modules.GridLevelModule;
import modules.ModelDbModule.GridProfitPair;
import com.google.common.primitives.Doubles;
import com.google.common.primitives.Ints;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.FontWeight;

public class ComponentUtilsModule {

    // Константы для расчетов (встроенные из TradingUtils)
    private static final BigDecimal MIN_ORDER_AMOUNT = new BigDecimal("11");
    private static final int CALCULATION_SCALE = 12;
    
    // Константы для отрисовки (встроенные из GridChart)
    private static final Color BACKGROUND_COLOR = Color.TRANSPARENT;
    private static final Color GRID_LINE_COLOR = Color.FIREBRICK;
    private static final Color PRICE_TEXT_COLOR = Color.WHITE;
    private static final Color ORDER_BAR_COLOR = Color.LIGHTBLUE;
    private static final Color AMOUNT_TEXT_COLOR = Color.WHITE;
    private static final Color PROFIT_BAR_COLOR = Color.LIGHTGREEN;
    private static final Color LEGEND_TEXT_COLOR = Color.WHITE;
    private static final Color FILLED_GRID_LINE_COLOR = Color.web("#1BB394");
    private static final double BASE_GRID_HEIGHT = 30;
    private static final double MIN_LEVEL_SPACING = 25;
    private static final double PADDING = 20;
    private static final javafx.scene.text.Font INTER_FONT = javafx.scene.text.Font.font("Inter", FontWeight.NORMAL, 12);

    // === НЕЗАВИСИМЫЕ УТИЛИТЫ ===

    public static Double getTextFieldDoubleValue(TextField txtFld) {
        if (txtFld.getText().isBlank()) {
            throw new ParseExceptionModule(String.format("`%s` field cannot be empty.", 
                txtFld.getAccessibleText()));
        }
        return Optional.ofNullable(Doubles.tryParse(txtFld.getText()))
            .orElseThrow(() -> new ParseExceptionModule(String.format(
                "`%s` field has incorrect format. Should be float.",
                txtFld.getAccessibleText()))
            );
    }

    public static Integer getTextFieldIntValue(TextField txtFld) {
        if (txtFld.getText().isBlank()) {
            throw new ParseExceptionModule(String.format("`%s` field cannot be empty.", 
                txtFld.getAccessibleText()));
        }
        return Optional.ofNullable(Ints.tryParse(txtFld.getText()))
            .orElseThrow(() -> new ParseExceptionModule(String.format(
                "`%s` field has incorrect format. Should be integer.",
                txtFld.getAccessibleText())));
    }

    public static Alert getConfirmationDialog(String contentText) {
        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation Dialog");
        alert.setHeaderText("Are you sure you want to proceed?");
        alert.setContentText(contentText);
        return alert;
    }

    // === ВСТРОЕННЫЕ MATH UTILS ===
    private static BigDecimal getDecimal(double value) {
        var b = new BigDecimal(value, MathContext.DECIMAL64);
        return b.setScale(10, RoundingMode.HALF_DOWN).stripTrailingZeros();
    }

    // === ВСТРОЕННЫЕ TRADING UTILS ===
    public static List<GridLevelModule> calculateGeometricGridLevels(double startPrice, double endPrice, 
                                                     int gridCount, double totalInvestment,
                                                     double geometricRatio, double baseAmount) {
        List<GridLevelModule> levels = new ArrayList<>(gridCount);
        
        double r = geometricRatio;
        double S = endPrice - startPrice;
        double d = (S * (1 - r)) / (1 - Math.pow(r, gridCount));
        
        List<BigDecimal> prices = new ArrayList<>(gridCount);
        prices.add(getDecimal(startPrice));
        
        BigDecimal currentPrice = getDecimal(startPrice);
        for (int i = 1; i < gridCount; i++) {
            BigDecimal step = getDecimal(d * Math.pow(r, i-1));
            currentPrice = currentPrice.add(step);
            prices.add(currentPrice);
        }

        BigDecimal actualRange = prices.get(prices.size() - 1).subtract(prices.get(0));
        BigDecimal targetRange = getDecimal(endPrice - startPrice);
        BigDecimal scaleFactor = targetRange.divide(actualRange, CALCULATION_SCALE, RoundingMode.HALF_DOWN);
        
        for (int i = 0; i < prices.size(); i++) {
            prices.set(i, prices.get(i).subtract(getDecimal(startPrice))
                .multiply(scaleFactor)
                .add(getDecimal(startPrice))
                .setScale(CALCULATION_SCALE, RoundingMode.HALF_DOWN));
        }

        int peakPosition = (int) Math.round(gridCount * 0.3);
        BigDecimal baseOrderAmount = new BigDecimal(String.valueOf(baseAmount));
        BigDecimal step = new BigDecimal("10");
        List<BigDecimal> amounts = new ArrayList<>(gridCount);

        for (int i = 0; i < peakPosition; i++) {
            BigDecimal amount = baseOrderAmount.add(step.multiply(getDecimal(i)));
            amounts.add(amount);
        }

        BigDecimal peakAmount = amounts.get(peakPosition - 1);
        BigDecimal remainingGrids = getDecimal(gridCount - peakPosition);
        BigDecimal decreaseStep = (peakAmount.subtract(baseOrderAmount))
            .divide(remainingGrids, CALCULATION_SCALE, RoundingMode.HALF_DOWN);

        for (int i = peakPosition; i < gridCount; i++) {
            BigDecimal amount = peakAmount.subtract(
                decreaseStep.multiply(getDecimal(i - peakPosition + 1)));
            amounts.add(amount);
        }

        BigDecimal currentSum = amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal adjustmentFactor = getDecimal(totalInvestment)
            .divide(currentSum, CALCULATION_SCALE, RoundingMode.HALF_DOWN);

        for (int i = 0; i < amounts.size(); i++) {
            BigDecimal adjustedAmount = amounts.get(i).multiply(adjustmentFactor);
            amounts.set(i, adjustedAmount.compareTo(MIN_ORDER_AMOUNT) < 0 ? 
                MIN_ORDER_AMOUNT : adjustedAmount);
        }

        for (int i = 0; i < gridCount; i++) {
            levels.add(new GridLevelModule(prices.get(i), amounts.get(i)));
        }

        return levels;
    }

    // === ВСТРОЕННЫЕ GRID CHART МЕТОДЫ ===
    
    public static void cleanBotGridCanvas(Canvas canvas) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        // Убираем заливку фона - оставляем прозрачным

        double gridSize = canvas.getHeight() / 7;
        gc.setLineWidth(1);

        for (double y = canvas.getHeight(); y >= 0; y -= gridSize) {
            gc.setStroke(Color.GRAY);
            gc.strokeLine(0, y, canvas.getWidth(), y);
        }
    }

    public static void drawBotGridWithLevels(Canvas canvas, List<GridLevelModule> levels, int precision, double zoomFactor) {
        if (levels == null || levels.isEmpty()) {
            GridChartModule.drawGridLevels(canvas, java.util.List.of(), precision, zoomFactor);
            return;
        }
        GridChartModule.drawGridLevels(canvas, levels, precision, zoomFactor);
    }

    /**
     * Форматирование цены для отображения
     */
    private static String formatPriceForDisplay(double price, int precision) {
        return new BigDecimal(price)
            .setScale(precision, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString();
    }

    public static double getTextWidth(GraphicsContext gc, String text) {
        Text textNode = new Text(text);
        textNode.setFont(gc.getFont());
        return textNode.getBoundsInLocal().getWidth();
    }
}
}