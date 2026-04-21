//src/main/java/com/alex/andreiev/bn/gridbot/modules/GridChartModule.java
package modules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import modules.GridLevelModule;
import modules.ModelDbModule.GridProfitPair;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.FontWeight;

public class GridChartModule {

    /** Подпись уровня как на polymarket.com: вероятность YES в процентах (0.65 → 65%). */
    private static String formatYesProbabilityPercent(BigDecimal price) {
        double p = price.doubleValue();
        double pct = p * 100.0;
        if (Double.isNaN(pct) || Double.isInfinite(pct)) {
            return "?";
        }
        if (Math.abs(pct - Math.rint(pct)) < 0.04) {
            return String.format(Locale.US, "%.0f%%", pct);
        }
        return String.format(Locale.US, "%.1f%%", pct);
    }
    
    // Настройки цветов
    private static final Color BACKGROUND_COLOR = Color.TRANSPARENT;
    private static final Color GRID_LINE_COLOR = Color.FIREBRICK;
    private static final Color PRICE_TEXT_COLOR = Color.WHITE;
    private static final Color ORDER_BAR_COLOR = Color.LIGHTBLUE;
    private static final Color AMOUNT_TEXT_COLOR = Color.WHITE;
    private static final Color PROFIT_BAR_COLOR = Color.LIGHTGREEN;
    private static final Color LEGEND_TEXT_COLOR = Color.WHITE;
    private static final Color FILLED_GRID_LINE_COLOR = Color.web("#1BB394");
    private static final double BUTTON_MARGIN_FROM_FUNDS = 80;
    
    // Настройки размеров
    private static final double BASE_GRID_HEIGHT = 30;
    private static final double MIN_LEVEL_SPACING = 25;
    private static final double LEGEND_BOX_SIZE = 10;
    private static final double LEGEND_TEXT_OFFSET = 20;
    private static final double PADDING = 20;

    // Настройки шрифта
    private static final javafx.scene.text.Font INTER_FONT = javafx.scene.text.Font.font("Inter", FontWeight.NORMAL, 12);
    
    public static void cleanCanvas(Canvas canvas) {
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
    
    public static void drawGridLevels(Canvas canvas, List<GridLevelModule> levels, int precision, double zoomFactor) {
        if (levels == null || levels.isEmpty()) {
            drawEmptyGridPreview(canvas);
            return;
        }
        
        GraphicsContext gc = canvas.getGraphicsContext2D();
        
        // === ЦВЕТОВАЯ СХЕМА ===
        final Color BACKGROUND_COLOR = Color.rgb(18, 18, 18);
        final Color GRID_LINE_COLOR = Color.rgb(28, 179, 148, 0.4);
        final Color PRICE_LINE_COLOR = Color.rgb(28, 179, 148, 0.8);
        final Color TEXT_COLOR = Color.WHITE;
        final Color LEVEL_POINT_COLOR = Color.rgb(28, 179, 148);
        final Color FUNDS_BAR_COLOR = Color.rgb(28, 179, 148, 0.6);
        
        
        // === РАЗМЕРЫ ===
        double canvasWidth = canvas.getWidth();
        double canvasHeight = canvas.getHeight();
        
        final double MARGIN_LEFT = 150;
        final double MARGIN_RIGHT = 150;
        final double MARGIN_TOP = 40;
        final double MARGIN_BOTTOM = 40;
        final double FUNDS_BAR_WIDTH = 60;
        final double PRICE_TEXT_X = MARGIN_LEFT - 15;
        
        double workingWidth = canvasWidth - MARGIN_LEFT - MARGIN_RIGHT;
        double workingHeight = canvasHeight - MARGIN_TOP - MARGIN_BOTTOM;
        
        // === ОЧИСТКА ===
        gc.clearRect(0, 0, canvasWidth, canvasHeight);
        gc.setFill(BACKGROUND_COLOR);
        gc.fillRect(0, 0, canvasWidth, canvasHeight);
        
        // === РАСЧЕТ ЦЕНОВЫХ ГРАНИЦ ===
        BigDecimal minPrice = levels.stream()
            .map(level -> level.price)
            .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        
        BigDecimal maxPrice = levels.stream()
            .map(level -> level.price)
            .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        
        BigDecimal priceRange = maxPrice.subtract(minPrice);
        if (priceRange.equals(BigDecimal.ZERO)) {
            priceRange = maxPrice.multiply(new BigDecimal("0.1"));
        }
        
        BigDecimal padding = priceRange.multiply(new BigDecimal("0.05"));
        minPrice = minPrice.subtract(padding);
        maxPrice = maxPrice.add(padding);
        priceRange = maxPrice.subtract(minPrice);
        
        BigDecimal maxOrderAmount = levels.stream()
            .map(level -> level.orderAmount)
            .max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        
        // === ОСНОВНАЯ СЕТКА ===
        gc.setStroke(GRID_LINE_COLOR);
        gc.setLineWidth(1.0);
        gc.setLineDashes(null);
        
        for (int i = 0; i <= 4; i++) {
            double x = MARGIN_LEFT + (workingWidth / 4) * i;
            gc.strokeLine(x, MARGIN_TOP, x, MARGIN_TOP + workingHeight);
        }
        
        // === ОТРИСОВКА ВСЕХ ГРИДОВ ===
        for (int i = 0; i < levels.size(); i++) {
            GridLevelModule level = levels.get(i);
            double buyPrice = level.price.doubleValue();
            double orderAmount = level.orderAmount.doubleValue();
            
            double buyY = MARGIN_TOP + workingHeight - 
                        ((buyPrice - minPrice.doubleValue()) / priceRange.doubleValue()) * workingHeight;
            
            // === BUY ЛИНИЯ ===
            gc.setStroke(PRICE_LINE_COLOR);
            gc.setLineWidth(1.5);
            gc.strokeLine(MARGIN_LEFT, buyY, MARGIN_LEFT + workingWidth, buyY);
            
            // === ПОЛОСКА СРЕДСТВ ===
            double normalizedAmount = orderAmount / maxOrderAmount.doubleValue();
            double barWidth = normalizedAmount * FUNDS_BAR_WIDTH;
            
            gc.setFill(FUNDS_BAR_COLOR);
            double barX = MARGIN_LEFT + workingWidth + 10;
            double barY = buyY - 8;
            gc.fillRect(barX, barY, barWidth, 16);
            
            gc.setStroke(LEVEL_POINT_COLOR);
            gc.setLineWidth(1);
            gc.strokeRect(barX, barY, FUNDS_BAR_WIDTH, 16);
            
            // Текст суммы
            gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 10));
            gc.setFill(TEXT_COLOR);
            String fundsText = String.format("$%.3f", orderAmount);
            gc.fillText(fundsText, barX + FUNDS_BAR_WIDTH + 5, buyY + 4);
            
            // === ТОЧКА BUY УРОВНЯ ===
            gc.setFill(LEVEL_POINT_COLOR);
            double pointRadius = 4;
            gc.fillOval(MARGIN_LEFT - pointRadius, buyY - pointRadius, 
                    pointRadius * 2, pointRadius * 2);
            
            // === BUY ЦЕНА ===
            gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 11));
            gc.setFill(TEXT_COLOR);
            
            String buyPriceText = String.format("#%d  B:%s", i + 1, formatYesProbabilityPercent(level.price));
            javafx.scene.text.Text textMeasure = new javafx.scene.text.Text(buyPriceText);
            textMeasure.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 11));
            double textWidth = textMeasure.getBoundsInLocal().getWidth();
            double textX = PRICE_TEXT_X - textWidth;
            gc.fillText(buyPriceText, textX, buyY + 4);
        }
        
        // === ЗАГОЛОВКИ ===
        gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.BOLD, 12));
        gc.setFill(TEXT_COLOR);
        gc.fillText("PRICE (# · % YES)", MARGIN_LEFT - 125, MARGIN_TOP - 15);
        gc.fillText("FUNDS", MARGIN_LEFT + workingWidth + 10, MARGIN_TOP - 15);
    }

    /**
     * Пустой превью когда нет данных
     */
    private static void drawEmptyGridPreview(Canvas canvas) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        
        final Color PANEL_BG = Color.rgb(22, 22, 22);
        final Color TEXT_COLOR = Color.rgb(230, 230, 230, 0.95);
        
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setFill(PANEL_BG);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        
        gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 14));
        gc.setFill(TEXT_COLOR);
        String message = "Выберите рынок и параметры — здесь появится превью сетки";
        
        double textWidth = message.length() * 8;
        double x = (canvas.getWidth() - textWidth) / 2;
        double y = canvas.getHeight() / 2;
        
        gc.fillText(message, x, y);
        
        gc.setStroke(Color.rgb(28, 179, 148, 0.3));
        gc.setLineWidth(1);
        
        double[] dashPattern = {5, 5};
        gc.setLineDashes(dashPattern);
        
        for (int i = 1; i < 5; i++) {
            double lineY = (canvas.getHeight() / 5) * i;
            gc.strokeLine(50, lineY, canvas.getWidth() - 50, lineY);
        }
        
        for (int i = 1; i < 4; i++) {
            double lineX = (canvas.getWidth() / 4) * i;
            gc.strokeLine(lineX, 50, lineX, canvas.getHeight() - 50);
        }
        
        gc.setLineDashes(null);
    }
    
public static void drawGridWithProfitInfo(Canvas canvas, List<GridLevelModule> levels, int precision, 
                                        Set<Double> buyOrderPrices, List<GridProfitPair> gridTotals,
                                        Set<Double> manualSellOrders) {
    if (levels == null || levels.isEmpty()) {
        drawEmptyGridPreview(canvas);
        return;
    }
    
    GraphicsContext gc = canvas.getGraphicsContext2D();
    
    final Color BACKGROUND_COLOR = Color.rgb(18, 18, 18);
    final Color GRID_LINE_COLOR = Color.rgb(28, 179, 148, 0.4);
    final Color PRICE_LINE_COLOR = Color.rgb(28, 179, 148, 0.8);
    final Color TEXT_COLOR = Color.WHITE;
    final Color LEVEL_POINT_COLOR = Color.rgb(28, 179, 148);
    final Color FUNDS_BAR_COLOR = Color.rgb(28, 179, 148, 0.6);
    final Color FILLED_GRID_LINE_COLOR = Color.rgb(28, 179, 148, 1.0);
    final Color UNFILLED_GRID_LINE_COLOR = Color.FIREBRICK;
    
    
    double canvasWidth = canvas.getWidth();
    double canvasHeight = canvas.getHeight();
    
    final double MARGIN_LEFT = 150;
    final double MARGIN_RIGHT = 150;
    final double MARGIN_TOP = 40;
    final double MARGIN_BOTTOM = 40;
    final double FUNDS_BAR_WIDTH = 60;
    final double PRICE_TEXT_X = MARGIN_LEFT - 15;
    
    double workingWidth = canvasWidth - MARGIN_LEFT - MARGIN_RIGHT;
    double workingHeight = canvasHeight - MARGIN_TOP - MARGIN_BOTTOM;
    
    gc.clearRect(0, 0, canvasWidth, canvasHeight);
    
    BigDecimal minPrice = levels.stream()
        .map(level -> level.price)
        .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    
    BigDecimal maxPrice = levels.stream()
        .map(level -> level.price)
        .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    
    BigDecimal priceRange = maxPrice.subtract(minPrice);
    if (priceRange.equals(BigDecimal.ZERO)) {
        priceRange = maxPrice.multiply(new BigDecimal("0.1"));
    }
    
    BigDecimal padding = priceRange.multiply(new BigDecimal("0.05"));
    minPrice = minPrice.subtract(padding);
    maxPrice = maxPrice.add(padding);
    priceRange = maxPrice.subtract(minPrice);
    
    BigDecimal maxOrderAmount = levels.stream()
        .map(level -> level.orderAmount)
        .max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
    
    gc.setStroke(GRID_LINE_COLOR);
    gc.setLineWidth(1.0);
    gc.setLineDashes(null);
    
    for (int i = 0; i <= 4; i++) {
        double x = MARGIN_LEFT + (workingWidth / 4) * i;
        gc.strokeLine(x, MARGIN_TOP, x, MARGIN_TOP + workingHeight);
    }
    
    for (int i = 0; i < levels.size(); i++) {
        GridLevelModule level = levels.get(i);
        double buyPrice = level.price.doubleValue();
        double orderAmount = level.orderAmount.doubleValue();
        
        double buyY = MARGIN_TOP + workingHeight - 
                    ((buyPrice - minPrice.doubleValue()) / priceRange.doubleValue()) * workingHeight;
        
        boolean hasManualSell = manualSellOrders != null && manualSellOrders.stream()
            .anyMatch(sellPrice -> Math.abs(sellPrice - buyPrice) < 0.0001);

        if (hasManualSell || buyOrderPrices.contains(buyPrice)) {
            gc.setStroke(FILLED_GRID_LINE_COLOR);
        } else {
            gc.setStroke(UNFILLED_GRID_LINE_COLOR);
        }
        gc.setLineWidth(1.5);
        gc.strokeLine(MARGIN_LEFT, buyY, MARGIN_LEFT + workingWidth, buyY);
        
        double normalizedAmount = orderAmount / maxOrderAmount.doubleValue();
        double barWidth = normalizedAmount * FUNDS_BAR_WIDTH;
        
        gc.setFill(FUNDS_BAR_COLOR);
        double barX = MARGIN_LEFT + workingWidth + 10;
        double barY = buyY - 8;
        gc.fillRect(barX, barY, barWidth, 16);
        
        gc.setStroke(LEVEL_POINT_COLOR);
        gc.setLineWidth(1);
        gc.strokeRect(barX, barY, FUNDS_BAR_WIDTH, 16);
        
        gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 10));
        gc.setFill(TEXT_COLOR);
        String fundsText = String.format("$%.3f", orderAmount);
        gc.fillText(fundsText, barX + FUNDS_BAR_WIDTH + 5, buyY + 4);

        double buttonX = barX + FUNDS_BAR_WIDTH + 55;
        double buttonY = buyY - 6;
        
        if (hasManualSell) {
            gc.setFill(Color.rgb(28, 179, 148));
            gc.fillRect(buttonX, buttonY, 12, 12);
            gc.setStroke(Color.rgb(28, 179, 148));
        } else {
            gc.setFill(Color.FIREBRICK);
            gc.fillRect(buttonX, buttonY, 12, 12);
            gc.setStroke(Color.FIREBRICK);
        }


        gc.setLineWidth(1);
        gc.strokeRect(buttonX, buttonY, 12, 12);

        
        if (buyOrderPrices.contains(buyPrice)) {
            gc.setFill(Color.web("#1BB394"));
        } else {
            gc.setFill(LEVEL_POINT_COLOR);
        }
        double pointRadius = 4;
        gc.fillOval(MARGIN_LEFT - pointRadius, buyY - pointRadius, 
                pointRadius * 2, pointRadius * 2);
        
        gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 11));
        gc.setFill(TEXT_COLOR);
        
        String buyPriceText = String.format("#%d  B:%s", i + 1, formatYesProbabilityPercent(level.price));
        javafx.scene.text.Text textMeasure = new javafx.scene.text.Text(buyPriceText);
        textMeasure.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.NORMAL, 11));
        double textWidth = textMeasure.getBoundsInLocal().getWidth();
        double textX = PRICE_TEXT_X - textWidth;
        gc.fillText(buyPriceText, textX, buyY + 4);
    }
    
    gc.setFont(javafx.scene.text.Font.font("Verdana", javafx.scene.text.FontWeight.BOLD, 12));
    gc.setFill(TEXT_COLOR);
    gc.fillText("PRICE (# · % YES)", MARGIN_LEFT - 125, MARGIN_TOP - 15);
    gc.fillText("FUNDS", MARGIN_LEFT + workingWidth + 10, MARGIN_TOP - 15);
}
    
    /**
     * Получает ширину текста для правильного позиционирования элементов
     */
    public static double getTextWidth(GraphicsContext gc, String text) {
        Text textNode = new Text(text);
        textNode.setFont(gc.getFont());
        return textNode.getBoundsInLocal().getWidth();
    }
}