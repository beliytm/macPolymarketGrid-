//src/main/java/com/alex/andreiev/bn/gridbot/modules/TradeGridModule.java.java
package modules;

import java.util.List;

import modules.TradeModule.OrderSide;
import modules.ViewModule.TradeVw;
import static modules.MathUtilsModule.getDecimal;

import javafx.beans.binding.Bindings;
import javafx.collections.ObservableList;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class TradeGridModule {

    /**
     * Создает ScrollPane с таблицей трейдов
     */
    public static ScrollPane createTradeGrid(ObservableList<TradeVw> trades) {
        ScrollPane scrollPane = new ScrollPane();
        GridPane gridPane = new GridPane();
        
        gridPane.setHgap(10);
        gridPane.setVgap(5);
        setupColumns(gridPane);
        addHeaders(gridPane);
        addTrades(gridPane, trades);

        scrollPane.prefWidth(ScrollPane.USE_COMPUTED_SIZE);
        scrollPane.prefHeight(ScrollPane.USE_COMPUTED_SIZE);
        scrollPane.setPadding(new Insets(5, 0, 0, 10));
        scrollPane.setContent(gridPane);
        
        return scrollPane;
    }

    private static void addTradeHeader(GridPane gridPane, TradeVw trade, int rowIndex, ObservableList<TradeVw> trades) {
        var profit = calculateProfit(trade, trades);
        var profitLabel = getTradeHeaderLabel("Profit: " + (profit != null ? profit.toString() : "--"));
        GridPane.setColumnSpan(profitLabel, 2);
        GridPane.setHalignment(profitLabel, HPos.RIGHT);
        gridPane.add(profitLabel, 4, rowIndex);
    }

    private static Double calculateProfit(TradeVw trade, ObservableList<TradeVw> trades) {
        var sellTrades = getSellTrades(trade, trades);
        if (sellTrades.isEmpty()) {
            return null; 
        }

        // Получаем сумму покупки с комиссией
        var buySum = trades.stream()
            .filter(t -> t.getOrderId().equals(trade.getOrderId()))
            .map(t -> getDecimal(t.getQuoteQty()).add(getDecimal(t.getConvertedCommission())))
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // Получаем сумму продажи с комиссией  
        var sellSum = sellTrades.stream()
            .map(t -> getDecimal(t.getQuoteQty()).subtract(getDecimal(t.getConvertedCommission())))
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // Вычисляем реальный профит
        var profit = sellSum.subtract(buySum);
        
        return profit.setScale(8, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private static void addTrades(GridPane gridPane, ObservableList<TradeVw> trades) {
        var rowIndex = 1;
        addRowSeparator(gridPane, rowIndex);
        rowIndex++;

        TradeVw prevTrade = null;
        for (var trade : trades) {
            if ((prevTrade != null) && (!prevTrade.getOrderId().equals(trade.getOrderId()))) {
                var sellTrades = getSellTrades(prevTrade, trades);
                if (!sellTrades.isEmpty()) {
                    for (var sellTrade : sellTrades) {
                        addTrade(gridPane, sellTrade, rowIndex);
                        rowIndex++;
                    }
                }
                addTradeHeader(gridPane, prevTrade, rowIndex, trades);
                rowIndex++;

                addRowSeparator(gridPane, rowIndex);
                rowIndex++;
            }

            if (!trade.getIsBuyer()) {
                break;
            }

            addTrade(gridPane, trade, rowIndex);
            rowIndex++;

            prevTrade = trade;
        }
    }

    private static void addTrade(GridPane gridPane, TradeVw trade, int rowIndex) {
        var timeLabel = getRegularTradeLabel(Bindings.createStringBinding(() ->
                trade.getTime() != null ? CommonUtilsModule.dateFormatter.format(trade.getTime()) : "",
            trade.timeProperty()));
        gridPane.add(timeLabel, 0, rowIndex);

        var sideLabel = getSideTradeLabel(trade.isBuyerProperty());
        gridPane.add(sideLabel, 1, rowIndex);

        var priceLabel = new Label();
        priceLabel.textProperty().bind(Bindings.createStringBinding(() -> getDecimal(trade.getPrice()).toPlainString(),
            trade.priceProperty()));

        gridPane.add(priceLabel, 2, rowIndex);

        var executedQtyLabel = getRegularTradeLabel(trade.qtyProperty().asString());
        gridPane.add(executedQtyLabel, 3, rowIndex);

        var totalLabel = getRegularTradeLabel(trade.quoteQtyProperty().asString());
        gridPane.add(totalLabel, 4, rowIndex);

        var commissionLabel = getRegularTradeLabel(Bindings.createStringBinding(() ->
            {
                var commission = trade.getConvertedCommission() != null ? getDecimal(trade.getConvertedCommission())
                    : getDecimal(trade.getCommission());
                var asset = trade.getConvertedCommissionAsset() != null ? trade.getConvertedCommissionAsset()
                    : trade.getCommissionAsset();
                return String.format("%s %s", commission.toPlainString(), asset);
            }, trade.convertedCommissionProperty())
        );
        gridPane.add(commissionLabel, 5, rowIndex);
    }

    private static List<TradeVw> getSellTrades(TradeVw trade, ObservableList<TradeVw> trades) {
        return trades.stream()
            .filter(t -> t.getOrderId().equals(trade.getSellOrderId()))
            .toList();
    }

    private static void addRowSeparator(GridPane gridPane, int rowIndex) {
        var separator = new Separator();
        GridPane.setColumnSpan(separator, 6); // Устанавливаем фиксированное количество колонок
        gridPane.addRow(rowIndex, separator);
    }

    private static void setupColumns(GridPane gridPane) {
        ColumnConstraints timeColumn = new ColumnConstraints();
        timeColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(timeColumn);

        ColumnConstraints sideColumn = new ColumnConstraints();
        sideColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(sideColumn);

        ColumnConstraints priceColumn = new ColumnConstraints();
        priceColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(priceColumn);

        ColumnConstraints executedQtyColumn = new ColumnConstraints();
        executedQtyColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(executedQtyColumn);

        ColumnConstraints totalColumn = new ColumnConstraints();
        totalColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(totalColumn);

        ColumnConstraints commissionColumn = new ColumnConstraints();
        commissionColumn.setPrefWidth(200);
        gridPane.getColumnConstraints().add(commissionColumn);
    }

    private static void addHeaders(GridPane gridPane) {
        gridPane.add(getHeaderLabel("Time"), 0, 0);
        gridPane.add(getHeaderLabel("Side"), 1, 0);
        gridPane.add(getHeaderLabel("Price"), 2, 0);
        gridPane.add(getHeaderLabel("Quantity"), 3, 0);
        gridPane.add(getHeaderLabel("Total"), 4, 0);
        gridPane.add(getHeaderLabel("Commission"), 5, 0);
    }

    private static Label getHeaderLabel(String text) {
        var label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, 13));
        return label;
    }

    private static Label getTradeHeaderLabel(String text) {
        var label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, 13));
        return label;
    }

    private static Label getRegularTradeLabel(javafx.beans.value.ObservableValue<String> observableValue) {
        var label = new Label();
        label.textProperty().bind(observableValue);
        return label;
    }
    
    private static Label getSideTradeLabel(javafx.beans.value.ObservableValue<Boolean> isBuyerProperty) {
        var label = getRegularTradeLabel(Bindings.createStringBinding(() ->
                isBuyerProperty.getValue() ? OrderSide.BUY.name() : OrderSide.SELL.name(),
            isBuyerProperty));

        label.setTextFill(isBuyerProperty.getValue() ? Color.GREEN : Color.INDIANRED);
        return label;
    }
}