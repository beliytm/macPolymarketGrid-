//src/main/java/com/alex/andreiev/bn/gridbot/modules/TableConfigurationModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.beans.binding.Bindings;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import modules.ViewModule.GridBotVw;
import modules.ViewModule.OrderVw;
import static modules.MathUtilsModule.getDecimal;

/**
 * Модуль для конфигурации таблиц в интерфейсе
 */
public class TableConfigurationModule extends BaseModule {
    
    // Централизованные стили для таблиц ботов
    private static final String BOT_TABLE_STYLE = 
        ".table-view { -fx-background-color: #121212; -fx-background-insets: 0; -fx-padding: 0; }" +
        ".table-view:focused { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-view .column-header-background { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-view .column-header { -fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 0 0 1 0; -fx-background-insets: 0; }" +
        ".table-view .column-header .label { -fx-text-fill: white; -fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal; }" +
        ".table-view .table-cell { -fx-background-color: #121212; -fx-text-fill: white; -fx-background-insets: 0; -fx-padding: 2px; -fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal; }" +
        ".table-row-cell { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-row-cell:selected { -fx-background-color: #1BB394 !important; -fx-text-fill: white !important; -fx-background-insets: 0; }" +
        ".table-row-cell:selected .table-cell { -fx-background-color: #1BB394 !important; -fx-text-fill: white !important; }" +
        ".table-view:focused .table-row-cell:selected { -fx-background-color: #1BB394 !important; }" +
        ".table-view:focused .table-row-cell:selected .table-cell { -fx-background-color: #1BB394 !important; }" +
        ".table-row-cell:odd { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-row-cell:even { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-view .filler { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-view .corner { -fx-background-color: #121212; -fx-background-insets: 0; }" +
        ".table-view .column-resize-line { -fx-background-color: transparent; -fx-pref-width: 0; }" +
        ".table-view .table-column { -fx-border-width: 0; }" +
        ".table-view .table-row-cell { -fx-border-width: 0 0 1 0; -fx-border-color: #1E1E1E; }" +
        ".table-view:focused { -fx-focus-color: transparent; -fx-faint-focus-color: transparent; }" +
        ".table-view .table-row-cell:focused { -fx-background-insets: 0; -fx-table-cell-border-color: transparent; }";

    // Настройки стилей (можно изменять здесь)
    private static final String HEADER_BACKGROUND_COLOR = "#1E1E1E";
    private static final String BORDER_COLOR = "white";
    private static final String TEXT_COLOR = "white";
    private static final String SELECTION_COLOR = "#1BB394";
    private static final String FONT_FAMILY = "'Inter'";
    private static final String BORDER_WIDTH = "1";
    
    public TableConfigurationModule() {
        super("TableConfiguration");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    /**
     * Конфигурация таблиц ботов (активных и отключенных)
     */
    public static void configureBotTables(
            TableView<GridBotVw> tbvActiveBots,
            TableColumn<GridBotVw, Long> tbvActiveBotsBotId,
            TableColumn<GridBotVw, String> tbvActiveBotsPair,
            TableColumn<GridBotVw, String> tbvActiveBotsRange,
            TableView<GridBotVw> tbvDisabledBots,
            TableColumn<GridBotVw, Long> tbvDisabledBotsBotId,
            TableColumn<GridBotVw, String> tbvDisabledBotsPair,
            TableColumn<GridBotVw, String> tbvDisabledBotsRange,
            javafx.beans.value.ChangeListener<GridBotVw> selectionChangeHandler) {
        
        // Применяем централизованные стили
        applyBotTableStyles(tbvActiveBots);
        applyBotTableStyles(tbvDisabledBots);
        
        // Конфигурация колонок активных ботов
        configureBotTableColumns(tbvActiveBotsBotId, tbvActiveBotsPair, tbvActiveBotsRange);
        
        // Конфигурация колонок отключенных ботов  
        configureBotTableColumns(tbvDisabledBotsBotId, tbvDisabledBotsPair, tbvDisabledBotsRange);

        // Настройка режима выбора
        tbvActiveBots.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        tbvDisabledBots.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // Добавление обработчиков выбора
        tbvActiveBots.getSelectionModel().selectedItemProperty().addListener(selectionChangeHandler);
        tbvDisabledBots.getSelectionModel().selectedItemProperty().addListener(selectionChangeHandler);
    }

    /**
     * Применение стилей к таблице ботов
     */
    private static void applyBotTableStyles(TableView<GridBotVw> tableView) {
        // Основные стили таблицы с белой обводкой
        tableView.setStyle(String.format(
            "-fx-background-color: #121212; " +
            "-fx-text-fill: %s; " +
            "-fx-border-color: %s; " +
            "-fx-border-width: %s; " +
            "-fx-background-insets: 0; " +
            "-fx-padding: 0;",
            TEXT_COLOR, BORDER_COLOR, BORDER_WIDTH
        ));
        
        // Применяем CSS стили
        tableView.getStylesheets().add("data:text/css," + BOT_TABLE_STYLE.replace(" ", "%20"));
    }

    /**
     * Конфигурация колонок таблицы ботов
     */
    private static void configureBotTableColumns(
            TableColumn<GridBotVw, Long> idColumn,
            TableColumn<GridBotVw, String> pairColumn, 
            TableColumn<GridBotVw, String> rangeColumn) {
        
        // Настройка колонки ID
        if (idColumn.getCellValueFactory() == null) {
            idColumn.setCellValueFactory(cd -> cd.getValue().idProperty().asObject());
        }
        idColumn.setStyle(String.format(
            "-fx-alignment: CENTER; " +
            "-fx-font-family: %s; " +
            "-fx-font-weight: normal; " +
            "-fx-text-fill: %s;",
            FONT_FAMILY, TEXT_COLOR
        ));
        
        // Настройка колонки Pair
        if (pairColumn.getCellValueFactory() == null) {
            pairColumn.setCellValueFactory(cd ->
                Bindings.concat(cd.getValue().assetProperty(), cd.getValue().operationAssetProperty()));
        }
        pairColumn.setStyle(String.format(
            "-fx-alignment: CENTER; " +
            "-fx-font-family: %s; " +
            "-fx-font-weight: normal; " +
            "-fx-text-fill: %s;",
            FONT_FAMILY, TEXT_COLOR
        ));
        
        // Настройка колонки Range
        if (rangeColumn.getCellValueFactory() == null) {
            rangeColumn.setCellValueFactory(BindingUtilsModule::getRangePriceCellStringBinding);
        }
        rangeColumn.setStyle(String.format(
            "-fx-alignment: CENTER; " +
            "-fx-font-family: %s; " +
            "-fx-font-weight: normal; " +
            "-fx-text-fill: %s;",
            FONT_FAMILY, TEXT_COLOR
        ));
    }

    /**
     * Метод для изменения цветовой схемы таблиц ботов
     */
    public static void updateBotTableColors(String headerBg, String borderColor, String textColor, String selectionColor) {
        // Здесь можно добавить логику для динамического изменения цветов
        // Пока что цвета задаются константами выше
    }
    
    /**
     * Конфигурация таблицы ордеров
     */
    public static void configureOrdersTable(
            TableView<OrderVw> tbvOrders,
            TableColumn<OrderVw, Long> tbvOrdersId,
            TableColumn<OrderVw, String> tbvOrdersSymbol,
            TableColumn<OrderVw, String> tbvOrdersPrice,
            TableColumn<OrderVw, Double> tbvOrdersOrigQty,
            TableColumn<OrderVw, Double> tbvOrdersExecutedQty,
            TableColumn<OrderVw, String> tbvOrdersStatus,
            TableColumn<OrderVw, String> tbvOrdersSide,
            TableColumn<OrderVw, String> tbvOrdersTime,
            javafx.collections.ObservableList<OrderVw> currentOrders) {
        
        tbvOrdersId.setCellValueFactory(cd -> cd.getValue().idProperty().asObject());
        tbvOrdersId.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersSymbol.setCellValueFactory(cd -> cd.getValue().symbolProperty());
        tbvOrdersSymbol.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersSide.setCellValueFactory(cd -> cd.getValue().sideProperty().asString());
        tbvOrdersSide.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersPrice.setCellValueFactory(cd -> Bindings.createStringBinding(() ->
            getDecimal(cd.getValue().getPrice()).toPlainString(), cd.getValue().priceProperty()));
        tbvOrdersPrice.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersOrigQty.setCellValueFactory(cd -> cd.getValue().origQtyProperty().asObject());
        tbvOrdersOrigQty.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersExecutedQty.setCellValueFactory(cd -> cd.getValue().executedQtyProperty().asObject());
        tbvOrdersExecutedQty.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrdersStatus.setCellValueFactory(cd -> cd.getValue().statusProperty().asString());
        tbvOrdersStatus.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        var formatter = CommonUtilsModule.dateFormatter;
        tbvOrdersTime.setCellValueFactory(cd -> Bindings.createStringBinding(() ->
                cd.getValue().getTime() != null ? formatter.format(cd.getValue().getTime()) : "",
            cd.getValue().timeProperty()));
        tbvOrdersTime.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        
        tbvOrders.setItems(currentOrders);
        tbvOrders.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // Применяем стилизацию аналогичную Trade History
        tbvOrders.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: white; -fx-border-width: 1; -fx-border-radius: 5; -fx-background-insets: 0; -fx-padding: 0;");

        String headerStyle = 
            ".table-view { -fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0; }" +
            ".table-view:focused { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-view .column-header-background { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-view .column-header { -fx-background-color: transparent; -fx-border-color: white; -fx-border-width: 0 0 1 0; -fx-background-insets: 0; }" +
            ".table-view .column-header .label { -fx-text-fill: white; -fx-alignment: CENTER; }" +
            ".table-view .table-cell { -fx-background-color: transparent; -fx-text-fill: white; -fx-background-insets: 0; -fx-padding: 2px; -fx-alignment: CENTER; }" +
            ".table-row-cell { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-row-cell:selected { -fx-background-color: #1BB394 !important; -fx-text-fill: white !important; -fx-background-insets: 0; }" +
            ".table-row-cell:selected .table-cell { -fx-background-color: #1BB394 !important; -fx-text-fill: white !important; }" +
            ".table-view:focused .table-row-cell:selected { -fx-background-color: #1BB394 !important; }" +
            ".table-view:focused .table-row-cell:selected .table-cell { -fx-background-color: #1BB394 !important; }" +
            ".table-row-cell:odd { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-row-cell:even { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-view .filler { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-view .corner { -fx-background-color: transparent; -fx-background-insets: 0; }" +
            ".table-view .column-resize-line { -fx-background-color: transparent; }" +
            ".table-view .column-resize-line { -fx-pref-width: 0; }" +
            ".table-view .table-column { -fx-border-width: 0; }" +
            ".table-view .table-row-cell { -fx-border-width: 0 0 1 0; -fx-border-color: #1E1E1E; }" +
            ".table-view:focused { -fx-focus-color: transparent; -fx-faint-focus-color: transparent; }" +
            ".table-view .table-row-cell:focused { -fx-background-insets: 0; -fx-table-cell-border-color: transparent; }";
                
        tbvOrders.getStylesheets().add("data:text/css," + headerStyle.replace(" ", "%20"));
    }
    
    @Override
    public int getLoadPriority() {
        return 91;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"BindingUtils", "CommonUtils", "MathUtils", "View"};
    }
}