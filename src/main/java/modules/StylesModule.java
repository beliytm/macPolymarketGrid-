//src/main/java/com/alex/andreiev/bn/gridbot/modules/StylesModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.scene.Scene;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Модуль для применения глобальных стилей приложения
 */
public class StylesModule extends BaseModule {

    private static final Logger log = LogManager.getLogger(StylesModule.class);
    private static final Set<Scene> scenesWithGlobalStyles =
        Collections.newSetFromMap(new WeakHashMap<>());

    public StylesModule() {
        super("Styles");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    public static void applyGlobalStyles(Scene scene) {
        if (scene == null || !scenesWithGlobalStyles.add(scene)) {
            return;
        }
        String globalStyle = 
            "* { -fx-focus-color: transparent; -fx-faint-focus-color: transparent; }" +
            ".table-view, .table-view:focused { -fx-background-insets: 0; -fx-padding: 0; -fx-border-width: 0; }" +
            ".table-view .column-header-background { -fx-background-insets: 0; }" +
            ".table-view .column-header, .table-view .filler { -fx-background-insets: 0; -fx-border-width: 0; }" +
            ".table-view .show-hide-columns-button { -fx-background-insets: 0; }" +
            ".list-view, .list-view:focused { -fx-background-insets: 0; -fx-padding: 0; }" +
            ".list-cell:filled:selected, .list-cell:filled:selected:focused { -fx-background-insets: 0; -fx-background-color: #1BB394; }" +
            ".list-cell { -fx-background-insets: 0; -fx-padding: 0.25em; -fx-text-fill: white; -fx-background-color: transparent; }" +
            ".tab-pane .tab { -fx-background-insets: 0; }" +
            ".tab-pane:focused .tab-header-area .headers-region .tab:selected .focus-indicator { -fx-border-width: 0; }" +
            ".split-pane, .split-pane:focused { -fx-background-insets: 0; -fx-padding: 0; }" +
            ".split-pane .split-pane-divider { -fx-background-color: #121212; -fx-padding: 0 0.5px 0 0.5px; }" +
            ".pagination, .pagination:focused { -fx-background-insets: 0; -fx-padding: 0; }" +
            ".pagination .pagination-control .control-box { -fx-background-insets: 0; }" +
            ".pagination .pagination-control .control-box * { -fx-background-insets: 0; }" +
            ".button, .button:focused { -fx-background-insets: 0; }" +
            ".menu-bar, .menu-bar:focused { -fx-background-insets: 0; -fx-padding: 0; }" +
            ".menu-item, .menu-item:focused { -fx-background-insets: 0; }" +
            "#telegramBtn { -fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-border-width: 0; -fx-padding: 6 10 6 10; -fx-background-radius: 0; -fx-border-radius: 0; -fx-background-insets: 0; }" +
            "#telegramBtn:hover { -fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 0; -fx-border-radius: 0; -fx-background-insets: 0; }";

        String tabStyle = 
            ".tab-pane .tab { -fx-background-radius: 3; -fx-border-radius: 3; -fx-border-width: 1; -fx-border-color: #AAAAAA; -fx-background-color: #121212; }" +
            ".tab-pane .tab .tab-label { -fx-text-fill: white; }" +
            ".tab-pane .tab:hover { -fx-background-color: rgba(27, 179, 148, 0.4); }" +
            ".tab-pane .tab:selected { -fx-background-color: #1BB394; -fx-border-color: #FFFFFF; }" +
            ".tab-pane .focus-indicator { -fx-border-width: 0; -fx-border-insets: 0; -fx-border-radius: 0; }" +
            ".tab-pane .tab-header-area { -fx-padding: 3 0 8 10; }" +
            ".tab-pane .tab-header-area .tab-header-background { -fx-background-color: transparent; }" +
            ".tab-pane .tab-content-area { -fx-background-color: transparent; }";

        String listViewStyle =
            "#logContainer { -fx-background-color: transparent; -fx-padding: 10 10 10 10; -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; }" +
            "#lvStatus { -fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1; -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; -fx-background-insets: 0; -fx-border-insets: 0; }" +
            "#lvStatus * { -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; }" +
            "#lvStatus .viewport { -fx-background-color: #121212; -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; -fx-background-insets: 0; }" +
            "#lvStatus .virtual-flow { -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; -fx-background-insets: 0; }" +
            "#lvStatus .clipped-container { -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; }" +
            "#lvStatus .sheet { -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; }" +
            "#lvStatus .list-cell { -fx-text-fill: white; -fx-background-color: transparent; -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; -fx-background-insets: 0; }" +
            "#lvStatus .list-cell:selected { -fx-background-color: #1BB394; -fx-border-radius: 0 !important; -fx-background-radius: 0 !important; -fx-background-insets: 0; }";
        
        log.info("[StylesModule] Applying global styles to scene: {}", scene);
        log.info("[StylesModule] globalStyle contains telegramBtn: {}", globalStyle.contains("telegramBtn"));

        scene.getRoot().getStylesheets().add("data:text/css," + globalStyle.replace(" ", "%20"));
        scene.getStylesheets().add("data:text/css," + tabStyle.replace(" ", "%20"));
        scene.getStylesheets().add("data:text/css," + listViewStyle.replace(" ", "%20"));

        log.info("[StylesModule] Total stylesheets on scene: {}", scene.getStylesheets().size());
        log.info("[StylesModule] All styles applied successfully");
    }
    
    @Override
    public int getLoadPriority() {
        return 80;
    }
}