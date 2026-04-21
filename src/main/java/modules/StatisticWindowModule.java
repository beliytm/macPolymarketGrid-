//src/main/java/com/alex/andreiev/bn/gridbot/modules/StatisticWindowModule.java
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import modules.ViewModule.StatisticVw;
import javafx.collections.ObservableList;

/**
 * Полное управление окном статистики
 * Один файл для всех стилей, размеров, поведения
 * Аналогично Active Orders
 */
public class StatisticWindowModule extends BaseModule {
    
    public StatisticWindowModule() {
        super("StatisticWindow");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    /**
     * Полная настройка таблицы статистики
     * Применяет все стили и конфигурацию
     */
    public static void configureStatisticTable(
            TableView<StatisticVw> tbvStatistic,
            ObservableList<StatisticVw> statisticList,
            VBox containerVBox) {
        
        // 1. Очищаем старые данные и стили
        tbvStatistic.getColumns().clear();
        tbvStatistic.getStylesheets().clear();
        
        // 2. Устанавливаем данные
        tbvStatistic.setItems(statisticList);
        
        // 3. Настраиваем контейнер VBox
        if (containerVBox != null) {
            containerVBox.setPadding(new Insets(5, 5, 5, 5));
            containerVBox.setSpacing(0);
            containerVBox.setStyle("-fx-background-color: transparent;");
        }
        
        // 4. Главные стили таблицы - прозрачный фон с белой обводкой
        applyMainTableStyles(tbvStatistic);
        
        // 5. Применяем CSS стили для ячеек
        applyCellStyles(tbvStatistic);
        
        // 6. Конфигурируем ячейки как интерактивные
        configureInteractiveCells(tbvStatistic);
    }
    
    private static void applyMainTableStyles(TableView<StatisticVw> tableView) {
        // Точно как Active Orders - белая обводка 1px, скруглённые углы 5px
        tableView.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-text-fill: white; " +
            "-fx-border-color: white; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 5; " +
            "-fx-background-radius: 5; " +
            "-fx-background-insets: 0; " +
            "-fx-padding: 0; " +
            "-fx-fit-to-width: true; " +
            "-fx-fit-to-height: true;"
        );
    }
    

 private static void applyCellStyles(TableView<StatisticVw> tableView) {
        String cellStyleCSS = 
            // Основная таблица - прозрачная
            ".table-view { " +
                "-fx-background-color: transparent; " +
                "-fx-background-insets: 0; " +
                "-fx-padding: 0; " +
                "-fx-table-cell-border-color: transparent; " +
            "}" +
            
            // Заголовок - прозрачный с белой линией снизу
            ".table-view .column-header-background { " +
                "-fx-background-color: transparent; " +
                "-fx-background-insets: 0; " +
                "-fx-padding: 0; " +
            "}" +
            ".table-view .column-header { " +
                "-fx-background-color: transparent; " +
                "-fx-border-color: white; " +
                "-fx-border-width: 0 0 1 0; " +
                "-fx-background-insets: 0; " +
                "-fx-padding: 0; " +
            "}" +
            ".table-view .column-header .label { " +
                "-fx-text-fill: white; " +
                "-fx-font-size: 12; " +
                "-fx-font-weight: bold; " +
                "-fx-alignment: CENTER; " +
            "}" +
            
            // Ячейки - ПОЛНОСТЬЮ ПРОЗРАЧНЫЕ, БЕЗ ФОНА
            ".table-view .table-cell { " +
                "-fx-background-color: transparent; " +
                "-fx-text-fill: white; " +
                "-fx-background-insets: 0; " +
                "-fx-padding: 2px; " +
                "-fx-alignment: CENTER_LEFT; " +
                "-fx-font-family: 'Inter'; " +
                "-fx-font-weight: normal; " +
                "-fx-font-size: 12; " +
                "-fx-border-width: 0; " +
            "}" +
            
            // Рядки - прозрачные БЕЗ ФОНА
            ".table-row-cell { " +
                "-fx-background-color: transparent; " +
                "-fx-background-insets: 0; " +
                "-fx-padding: 0; " +
                "-fx-border-width: 0 0 1 0; " +
                "-fx-border-color: #1E1E1E; " +
            "}" +
            
            // Выделенный рядок - прозрачный фон, без обводки
            ".table-row-cell:selected { " +
                "-fx-background-color: transparent !important; " +
                "-fx-text-fill: white !important; " +
                "-fx-background-insets: 0; " +
                "-fx-border-width: 0 !important; " +
            "}" +
            ".table-row-cell:selected .table-cell { " +
                "-fx-background-color: transparent !important; " +
                "-fx-text-fill: white !important; " +
                "-fx-border-color: transparent !important; " +
            "}" +
            ".table-view:focused .table-row-cell:selected { " +
                "-fx-background-color: transparent !important; " +
                "-fx-border-width: 0 !important; " +
            "}" +
            ".table-view:focused .table-row-cell:selected .table-cell { " +
                "-fx-background-color: transparent !important; " +
                "-fx-border-color: transparent !important; " +
            "}" +
            
            // Чередование рядов - оба прозрачные
            ".table-row-cell:odd { " +
                "-fx-background-color: transparent; " +
                "-fx-background-insets: 0; " +
            "}" +
            ".table-row-cell:even { " +
                "-fx-background-color: transparent; " +
                "-fx-background-insets: 0; " +
            "}" +
            
            // Вспомогательные элементы - прозрачные
            ".table-view .filler { " +
                "-fx-background-color: transparent; " +
                "-fx-padding: 0; " +
                "-fx-background-insets: 0; " +
            "}" +
            ".table-view .corner { " +
                "-fx-background-color: transparent; " +
                "-fx-padding: 0; " +
                "-fx-background-insets: 0; " +
            "}" +
            ".table-view .virtual-flow { " +
                "-fx-padding: 0; " +
                "-fx-background-insets: 0; " +
                "-fx-background-color: transparent; " +
            "}" +
            ".table-view .clipped-container { " +
                "-fx-padding: 0; " +
                "-fx-background-insets: 0; " +
                "-fx-background-color: transparent; " +
            "}" +
            ".table-view .sheet { " +
                "-fx-background-color: transparent; " +
            "}" +
            ".table-view .column-resize-line { " +
                "-fx-background-color: transparent; " +
                "-fx-pref-width: 0; " +
            "}" +
            ".table-view .table-column { " +
                "-fx-border-width: 0; " +
            "}" +
            
            // Фокус
            ".table-view:focused { " +
                "-fx-focus-color: transparent; " +
                "-fx-faint-focus-color: transparent; " +
            "}" +
            ".table-view .table-row-cell:focused { " +
                "-fx-background-insets: 0; " +
                "-fx-table-cell-border-color: transparent; " +
            "}";
        
        tableView.getStylesheets().add("data:text/css," + cellStyleCSS.replace(" ", "%20"));
    }
        
    /**
     * Конфигурируем ячейки для интерактивной таблицы статистики
     */
    private static void configureInteractiveCells(TableView<StatisticVw> tableView) {
        // Одна колонка для всей таблицы
        TableColumn<StatisticVw, StatisticVw> mainColumn = new TableColumn<>("STATISTICS");
        mainColumn.setSortable(false);
        mainColumn.setResizable(false);
        mainColumn.setCellFactory(col -> new InteractiveStatisticTableModule.StatisticRowCell());
        mainColumn.setCellValueFactory(cd -> new javafx.beans.property.SimpleObjectProperty<>(cd.getValue()));
        
        tableView.getColumns().add(mainColumn);
        tableView.setRowFactory(tv -> new InteractiveStatisticTableModule.ExpandableStatisticRow());
        
        // Делаем колонку на всю ширину
        tableView.widthProperty().addListener((obs, oldVal, newVal) -> {
            mainColumn.setPrefWidth(newVal.doubleValue() - 2); 
        });
    }
    
    @Override
    public int getLoadPriority() {
        return 93;
    }
}

