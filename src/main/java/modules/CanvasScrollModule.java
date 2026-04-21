//src/main/java/com/alex/andreiev/bn/gridbot/modules/CanvasScrollModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Модуль для управления Canvas с прокруткой
 * Автономный модуль для настройки Canvas внутри ScrollPane
 */
public class CanvasScrollModule {
    
    private static double baseGridHeight = 40; // Стандартная высота для одного грида
    
    /**
     * Настройка Canvas с ScrollPane для отображения сетки
     */
    public static void setupCanvasWithScroll(Canvas canvasGrid, HBox hBoxCanvas) {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(false);  // Отключаем расширение на всю ширину
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        
        // Ширина должна быть достаточной для отступов GridChartModule (~150+150) и полос объёма
        final double canvasW = 520;
        final double canvasH = 400;
        canvasGrid.setWidth(canvasW);
        canvasGrid.setHeight(canvasH);
        
        StackPane canvasWrapper = new StackPane();
        canvasWrapper.setMinWidth(canvasW);
        canvasWrapper.setPrefWidth(canvasW);
        canvasWrapper.getChildren().add(canvasGrid);
        canvasWrapper.setAlignment(Pos.CENTER_LEFT);
        
        HBox mainContainer = new HBox();
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setMinWidth(canvasW);
        mainContainer.setPrefWidth(canvasW);
        
        mainContainer.getChildren().add(canvasWrapper);
        
        Region spacer = new Region();
        spacer.setPrefWidth(8);
        mainContainer.getChildren().add(spacer);
        
        scrollPane.setContent(mainContainer);
        scrollPane.setMinViewportWidth(canvasW);
        scrollPane.setPrefViewportWidth(canvasW);
        
        // Помещаем всё в главный контейнер
        hBoxCanvas.getChildren().clear();
        hBoxCanvas.getChildren().add(scrollPane);
    }
    
    /**
     * Пересчет высоты Canvas на основе параметров сетки
     */
    public static void recalculateCanvasHeight(Canvas canvasGrid, ScrollPane scrollPane, 
                                             int gridCount, double startPrice, double endPrice, 
                                             double investmentSum, boolean linearSpacing,
                                             boolean uniformInvestment,
                                             double geometricRatio, 
                                             double baseAmount, double zoomFactor,
                                             modules.SymbolModule.Symbol currentSymbol) {
        try {
            System.out.println("Recalculating canvas height - Base Amount: " + baseAmount + 
                             ", Investment: " + investmentSum + ", Grid Count: " + gridCount);
                             
            if (currentSymbol != null && startPrice > 0 && endPrice > 0 && gridCount > 0) {
                // Рассчитываем точную высоту, учитывая количество гридов и зум-фактор
                double exactHeight = baseGridHeight * gridCount * zoomFactor;
                
                // Устанавливаем минимальную высоту для канваса
                double finalHeight = Math.max(300, exactHeight);
                
                System.out.println("Canvas height calculated: " + finalHeight + " (zoom: " + zoomFactor + ")");
                
                // Применяем новую высоту
                canvasGrid.setHeight(finalHeight);
                
                // Перерисовываем график
                var levels = TradingUtilsModule.calculateGridLevels(linearSpacing,
                    uniformInvestment,
                    startPrice, endPrice,
                    gridCount, investmentSum, geometricRatio, baseAmount, currentSymbol);
                
                if (levels != null && !levels.isEmpty()) {
                    System.out.println("Grid levels calculated: " + levels.size() + " levels");
                    modules.GridChartModule.drawGridLevels(canvasGrid, levels, 
                         currentSymbol.getQuoteAssetPrecision(), zoomFactor);
                    
                    // Скроллим к нижней части (первому гриду) при изменении параметров
                    Platform.runLater(() -> scrollPane.setVvalue(1.0));
                } else {
                    System.out.println("No grid levels calculated");
                }
            } else {
                System.out.println("Conditions not met for canvas recalculation");
            }
        } catch (Exception e) {
            System.out.println("Error in recalculateCanvasHeight: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Динамическое обновление размера канваса
     */
    public static void updateCanvasSize(Canvas canvasGrid, ScrollPane scrollPane,
                                      double startPrice, double endPrice, int gridCount,
                                      boolean linearSpacing,
                                      boolean uniformInvestment,
                                      double geometricRatio, double baseAmount, 
                                      double investmentSum, double zoomFactor,
                                      modules.SymbolModule.Symbol currentSymbol,
                                      double oldZoomFactor) {
        try {
            if (currentSymbol != null && startPrice > 0 && endPrice > 0 && gridCount > 0) {
                // Рассчитываем уровни сетки
                var levels = TradingUtilsModule.calculateGridLevels(linearSpacing,
                    uniformInvestment,
                    startPrice, endPrice,
                    gridCount, investmentSum, geometricRatio, baseAmount, currentSymbol);
                
                if (levels != null && !levels.isEmpty()) {
                    // Получаем высоту видимой области скроллпейна
                    double viewportHeight = scrollPane.getHeight();
                    
                    // Рассчитываем высоту содержимого, добавляя дополнительное пространство при большом зуме
                    // Увеличиваем множитель при зуме больше 3, чтобы гарантировать видимость всех гридов
                    double scaleFactor = zoomFactor > 3 ? zoomFactor * 2 : zoomFactor * 1.2;
                    double contentHeight = viewportHeight * scaleFactor * gridCount / 3;
                    
                    // Устанавливаем минимальную высоту равной (высоте видимой области * 3),
                    // чтобы избежать случаев, когда верхний грид не виден при максимальном скролле
                    double minHeight = viewportHeight * 3;
                    
                    // Установка высоты canvas с запасом для экстремальных случаев зума
                    double finalHeight = Math.max(minHeight, contentHeight);
                    canvasGrid.setHeight(finalHeight);
                    
                    // Перерисовываем график
                    modules.GridChartModule.drawGridLevels(canvasGrid, levels, 
                        currentSymbol.getQuoteAssetPrecision(), zoomFactor);
                    
                    // Прокручиваем к нижней части при первом рендеринге или изменении параметров,
                    // но не при изменении зума, чтобы пользователь мог исследовать разные области
                    if (oldZoomFactor == 0) {
                        Platform.runLater(() -> scrollPane.setVvalue(1.0));
                    }
                }
            }
        } catch (Exception e) {
            // Игнорируем ошибки при получении значений полей
        }
    }
    
    /**
     * Установка базовой высоты для одного грида
     */
    public static void setBaseGridHeight(double height) {
        baseGridHeight = height;
    }
    
    /**
     * Получение базовой высоты грида
     */
    public static double getBaseGridHeight() {
        return baseGridHeight;
    }
}