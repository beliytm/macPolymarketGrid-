//src/main/java/com/alex/andreiev/bn/gridbot/modules/WindowControlsModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.scene.control.Button;
import javafx.stage.Stage;

/**
 * Модуль для управления элементами управления окном
 * Обрабатывает кнопки свертывания, разворачивания и закрытия
 */
public class WindowControlsModule extends BaseModule {
    
    public WindowControlsModule() {
        super("WindowControls");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    /**
     * Настройка стилей кнопок управления окном
     */
    public static void setupWindowControlStyles(Button minimizeBtn, Button maximizeBtn, Button closeBtn) {
        // Делаем кнопки управления окном прозрачными
        minimizeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;");
        maximizeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;");
        
        // Добавляем эффекты при наведении
        minimizeBtn.setOnMouseEntered(e -> minimizeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.1); -fx-text-fill: white; -fx-border-width: 0;"));
        minimizeBtn.setOnMouseExited(e -> minimizeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;"));
        
        maximizeBtn.setOnMouseEntered(e -> maximizeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.1); -fx-text-fill: white; -fx-border-width: 0;"));
        maximizeBtn.setOnMouseExited(e -> maximizeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;"));
        
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle("-fx-background-color: rgba(255,0,0,0.3); -fx-text-fill: white; -fx-border-width: 0;"));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-width: 0;"));
    }
    
    /**
     * Обработчик сворачивания окна
     */
    public static void handleMinimize(Button minimizeBtn) {
        Stage stage = (Stage) minimizeBtn.getScene().getWindow();
        stage.setIconified(true);
    }
    
    /**
     * Обработчик разворачивания/восстановления окна
     */
    public static void handleMaximize(Button maximizeBtn) {
        Stage stage = (Stage) maximizeBtn.getScene().getWindow();
        stage.setMaximized(!stage.isMaximized());
        if (stage.isMaximized()) {
            maximizeBtn.setText("❐");
        } else {
            maximizeBtn.setText("□");
        }
    }
    
    /**
     * Обработчик закрытия окна
     */
    public static void handleClose(Button closeBtn) {
        Stage stage = (Stage) closeBtn.getScene().getWindow();
        stage.close();
    }
    
    @Override
    public int getLoadPriority() {
        return 85;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{};
    }
}