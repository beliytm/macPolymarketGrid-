//src/main/java/com/alex/andreiev/bn/gridbot/modules/MenuActionsModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.scene.control.Alert;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseEvent;
import javafx.scene.control.Button;

/**
 * Модуль для обработки действий меню приложения
 */
public class MenuActionsModule extends BaseModule {
    
    public MenuActionsModule() {
        super("MenuActions");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    /**
     * Показать контекстное меню File
     */
    public static void showFileMenu(MouseEvent event, 
                                   Runnable onConnect,
                                   Runnable onDisconnect, 
                                   Runnable onCreateBot,
                                   Runnable onSettings,
                                   Runnable onExit) {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem connectItem = new MenuItem("Connect");
        connectItem.setOnAction(e -> onConnect.run());
        
        MenuItem disconnectItem = new MenuItem("Disconnect");
        disconnectItem.setOnAction(e -> onDisconnect.run());
        
        MenuItem createBotItem = new MenuItem("Create a bot...");
        createBotItem.setOnAction(e -> onCreateBot.run());
        
        MenuItem settingsItem = new MenuItem("Settings...");
        settingsItem.setOnAction(e -> onSettings.run());
        
        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(e -> onExit.run());
        
        contextMenu.getItems().addAll(connectItem, disconnectItem, createBotItem, settingsItem, exitItem);
        
        Button source = (Button) event.getSource();
        contextMenu.show(source, event.getScreenX(), event.getScreenY());
    }
    
    /**
     * Показать контекстное меню Help
     */
    public static void showHelpMenu(MouseEvent event) {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem aboutItem = new MenuItem("About");
        aboutItem.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("About");
            alert.setHeaderText("Grid Bot");
            alert.setContentText("Version 1.0\nDeveloped by Alex Andreiev");
            alert.showAndWait();
        });
        
        contextMenu.getItems().add(aboutItem);
        
        Button source = (Button) event.getSource();
        contextMenu.show(source, event.getScreenX(), event.getScreenY());
    }
    
    @Override
    public int getLoadPriority() {
        return 90;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{};
    }
}