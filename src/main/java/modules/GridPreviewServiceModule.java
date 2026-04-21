//src/main/java/com/alex/andreiev/bn/gridbot/modules/GridPreviewServiceModule.java
package modules;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class GridPreviewServiceModule {
    private static final List<Consumer<GridPreviewData>> listeners = new CopyOnWriteArrayList<>();
    
    public static void addListener(Consumer<GridPreviewData> listener) {
        listeners.add(listener);
    }
    
    public static void removeListener(Consumer<GridPreviewData> listener) {
        listeners.remove(listener);
    }
    
    public static void updatePreview(List<GridLevelModule> levels, int precision, double zoomFactor) {
        var previewData = new GridPreviewData(levels, precision, zoomFactor);
        listeners.forEach(listener -> {
            try {
                listener.accept(previewData);
            } catch (Exception e) {
                // Игнорируем ошибки в слушателях
            }
        });
    }
    
    public static class GridPreviewData {
        public final List<GridLevelModule> levels;
        public final int precision;
        public final double zoomFactor;
        
        public GridPreviewData(List<GridLevelModule> levels, int precision, double zoomFactor) {
            this.levels = levels;
            this.precision = precision;
            this.zoomFactor = zoomFactor;
        }
    }
}