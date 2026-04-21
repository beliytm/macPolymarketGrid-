//src/main/java/com/alex/andreiev/bn/gridbot/modules/GridButtonsModule.java
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.util.List;
import java.util.Set;
import modules.GridLevelModule;

public class GridButtonsModule extends BaseModule {

    private static final double BUTTON_SIZE = 12;
    private static final double BUTTON_MARGIN_LEFT = 10;
    private static final Color BUTTON_FILL_COLOR = Color.rgb(28, 179, 148, 0.3);
    private static final Color BUTTON_BORDER_COLOR = Color.rgb(28, 179, 148);
    
    public GridButtonsModule() {
        super("GridButtonsModule");
    }

    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }

    @Override
    public int getLoadPriority() {
        return 78;
    }

    /**
     * Рисует квадратики справа от линий гридов
     */
    public static void drawGridButtons(Canvas canvas, List<GridLevelModule> levels, 
                                      int precision, Set<Double> buyOrderPrices,
                                      double minPriceValue, double maxPriceValue, 
                                      double priceRangeValue, double marginLeft, 
                                      double marginTop, double workingWidth, 
                                      double workingHeight) {
        if (levels == null || levels.isEmpty()) {
            return;
        }
        
        GraphicsContext gc = canvas.getGraphicsContext2D();
        
        for (int i = 0; i < levels.size(); i++) {
            GridLevelModule level = levels.get(i);
            double buyPrice = level.price.doubleValue();
            
            double buyY = marginTop + workingHeight - 
                        ((buyPrice - minPriceValue) / priceRangeValue) * workingHeight;
            
            double buttonX = marginLeft + workingWidth + BUTTON_MARGIN_LEFT;
            double buttonY = buyY - (BUTTON_SIZE / 2);
            
            gc.setFill(BUTTON_FILL_COLOR);
            gc.fillRect(buttonX, buttonY, BUTTON_SIZE, BUTTON_SIZE);
            
            gc.setStroke(BUTTON_BORDER_COLOR);
            gc.setLineWidth(1);
            gc.strokeRect(buttonX, buttonY, BUTTON_SIZE, BUTTON_SIZE);
        }
    }
}