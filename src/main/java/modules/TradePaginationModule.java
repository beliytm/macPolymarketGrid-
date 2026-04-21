//src/main/java/com/alex/andreiev/bn/gridbot/modules/TradePaginationModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import modules.ViewModule.TradeVw;
import modules.CommonUtilsModule;
import static modules.MathUtilsModule.getDecimal;
import java.util.List;

/**
 * Модуль для создания пагинации трейдов
 */
public class TradePaginationModule extends BaseModule {
    
    public TradePaginationModule() {
        super("TradePagination");
    }
    
    @Override
    public void initialize() throws Exception {
        isInitialized = true;
    }
    
    /**
     * Создает фабрику пагинации для трейдов
     */
    public static Node createTradePaginationFactory(int pageIndex, List<TradeVw> tradeListVw) {
        if (pageIndex < 0 || tradeListVw == null) {
            return null;
        }
        
        // Создаем TableView для трейдов аналогично Active Orders
        TableView<TradeVw> tradeTable = new TableView<>();
        
        // Настройка колонок
        TableColumn<TradeVw, String> timeColumn = new TableColumn<>("TIME");
        timeColumn.setCellValueFactory(cd -> Bindings.createStringBinding(() ->
            cd.getValue().getTime() != null ? CommonUtilsModule.dateFormatter.format(cd.getValue().getTime()) : "",
            cd.getValue().timeProperty()));
        timeColumn.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        timeColumn.setPrefWidth(130);
        
        TableColumn<TradeVw, String> sideColumn = new TableColumn<>("SIDE");
        sideColumn.setCellValueFactory(cd -> Bindings.createStringBinding(() ->
            cd.getValue().getIsBuyer() ? "BUY" : "SELL",
            cd.getValue().isBuyerProperty()));
        sideColumn.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        sideColumn.setPrefWidth(75);
        
        TableColumn<TradeVw, String> priceColumn = new TableColumn<>("PRICE");
        priceColumn.setCellValueFactory(cd -> Bindings.createStringBinding(() ->
            getDecimal(cd.getValue().getPrice()).toPlainString(),
            cd.getValue().priceProperty()));
        priceColumn.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        priceColumn.setPrefWidth(120);
        
        TableColumn<TradeVw, String> quantityColumn = new TableColumn<>("QUANTITY");
        quantityColumn.setCellValueFactory(cd -> cd.getValue().qtyProperty().asString());
        quantityColumn.setStyle("-fx-alignment: CENTER; -fx-font-family: 'Inter'; -fx-font-weight: normal;");
        quantityColumn.setPrefWidth(100);
        
        // Добавляем колонки
        tradeTable.getColumns().addAll(timeColumn, sideColumn, priceColumn, quantityColumn);
        
        // Настройка таблицы точно как в Active Orders
        tradeTable.setItems(FXCollections.observableArrayList(tradeListVw));
        tradeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tradeTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        
        // Настройка пользовательского отображения строк с подсветкой при выделении
        tradeTable.setRowFactory(tv -> {
            TableRow<TradeVw> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty()) {
                    TradeVw currentTrade = row.getItem();
                    tradeTable.getSelectionModel().clearSelection();
                    tradeTable.getSelectionModel().select(currentTrade);
                } else {
                    tradeTable.getSelectionModel().clearSelection();
                }
            });
            return row;
        });
        
        tradeTable.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: white; -fx-border-width: 1; -fx-border-radius: 5; -fx-background-insets: 0; -fx-padding: 0;");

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
                
        tradeTable.getStylesheets().add("data:text/css," + headerStyle.replace(" ", "%20"));
        
        return tradeTable;
    }
    
    @Override
    public int getLoadPriority() {
        return 92;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"CommonUtils", "MathUtils", "View"};
    }
}