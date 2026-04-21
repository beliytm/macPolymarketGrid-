//src/main/java/com/alex/andreiev/bn/gridbot/modules/ViewModule.java
package modules;

import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;
import modules.ModelDbModule.GridBotDb;
import javafx.beans.property.*;
import lombok.*;

import java.time.ZonedDateTime;

/**
 * Модуль для всех View классов (модели представления JavaFX)
 */
public class ViewModule {

    // ===== GridBotVw =====
    @AllArgsConstructor
    @Builder
    public static class GridBotVw {
        private final LongProperty id;
        private final SimpleStringProperty asset;
        private final SimpleStringProperty operationAsset;
        private final SimpleDoubleProperty startPrice;
        private final SimpleDoubleProperty endPrice;
        private final SimpleDoubleProperty investmentSum;
        private final SimpleIntegerProperty gridsCount;
        private final SimpleObjectProperty<ZonedDateTime> creationDate;
        private final SimpleObjectProperty<ZonedDateTime> disablingDate;
        private final SimpleBooleanProperty isDisabled;
        private final SimpleObjectProperty<TotalsVw> totals;

        public static class GridBotVwBuilder {
            private final LongProperty id = new SimpleLongProperty();
            private final SimpleStringProperty asset = new SimpleStringProperty();
            private final SimpleStringProperty operationAsset = new SimpleStringProperty();
            private final SimpleDoubleProperty startPrice = new SimpleDoubleProperty();
            private final SimpleDoubleProperty endPrice = new SimpleDoubleProperty();
            private final SimpleDoubleProperty investmentSum = new SimpleDoubleProperty();
            private final SimpleIntegerProperty gridsCount = new SimpleIntegerProperty();
            private final SimpleObjectProperty<ZonedDateTime> creationDate = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<ZonedDateTime> disablingDate = new SimpleObjectProperty<>();
            private final SimpleBooleanProperty isDisabled = new SimpleBooleanProperty();
            private final SimpleObjectProperty<TotalsVw> totals = new SimpleObjectProperty<>();

            public GridBotVw.GridBotVwBuilder id(Long id) {
                this.id.setValue(id);
                return this;
            }

            public GridBotVw.GridBotVwBuilder asset(String asset) {
                this.asset.setValue(asset);
                return this;
            }

            public GridBotVw.GridBotVwBuilder operationAsset(String operationAsset) {
                this.operationAsset.setValue(operationAsset);
                return this;
            }

            public GridBotVw.GridBotVwBuilder startPrice(Double startPrice) {
                this.startPrice.setValue(startPrice);
                return this;
            }

            public GridBotVw.GridBotVwBuilder endPrice(Double endPrice) {
                this.endPrice.setValue(endPrice);
                return this;
            }

            public GridBotVw.GridBotVwBuilder investmentSum(Double investmentSum) {
                this.investmentSum.setValue(investmentSum);
                return this;
            }

            public GridBotVw.GridBotVwBuilder gridsCount(Integer gridsCount) {
                this.gridsCount.setValue(gridsCount);
                return this;
            }

            public GridBotVw.GridBotVwBuilder creationDate(ZonedDateTime creationDate) {
                this.creationDate.setValue(creationDate);
                return this;
            }

            public GridBotVw.GridBotVwBuilder disablingDate(ZonedDateTime disablingDate) {
                this.disablingDate.setValue(disablingDate);
                return this;
            }

            public GridBotVw.GridBotVwBuilder isDisabled(Boolean isDisabled) {
                this.isDisabled.setValue(isDisabled);
                return this;
            }

            public GridBotVw.GridBotVwBuilder totals(TotalsVw totalsVw) {
                this.totals.setValue(totalsVw);
                return this;
            }
        }

        // Getters and Setters
        public Long getId() { return id.getValue(); }
        public void setId(Long id) { this.id.setValue(id); }
        public LongProperty idProperty() { return id; }

        public String getAsset() { return asset.getValue(); }
        public void setAsset(String value) { asset.setValue(value); }
        public SimpleStringProperty assetProperty() { return asset; }

        public String getOperationAsset() { return operationAsset.getValue(); }
        public void setOperationAsset(String value) { operationAsset.setValue(value); }
        public SimpleStringProperty operationAssetProperty() { return operationAsset; }

        public Double getStartPrice() { return startPrice.getValue(); }
        public void setStartPrice(Double value) { startPrice.setValue(value); }
        public SimpleDoubleProperty startPriceProperty() { return startPrice; }

        public double getEndPrice() { return endPrice.getValue(); }
        public void setEndPrice(Double value) { endPrice.setValue(value); }
        public SimpleDoubleProperty endPriceProperty() { return endPrice; }

        public double getInvestmentSum() { return investmentSum.getValue(); }
        public void setInvestmentSum(Double value) { investmentSum.setValue(value); }
        public SimpleDoubleProperty investmentSumProperty() { return investmentSum; }

        public Integer getGridsCount() { return gridsCount.getValue(); }
        public void setGridsCount(Integer value) { gridsCount.setValue(value); }
        public SimpleIntegerProperty gridsCountProperty() { return gridsCount; }

        public ZonedDateTime getCreationDate() { return creationDate.getValue(); }
        public void setCreationDate(ZonedDateTime value) { creationDate.setValue(value); }
        public SimpleObjectProperty<ZonedDateTime> creationDateProperty() { return creationDate; }

        public ZonedDateTime getDisablingDate() { return disablingDate.getValue(); }
        public void setDisablingDate(ZonedDateTime value) { disablingDate.setValue(value); }
        public SimpleObjectProperty<ZonedDateTime> disablingDateProperty() { return disablingDate; }

        public Boolean getIsDisabled() { return isDisabled.getValue(); }
        public void setIsDisabled(Boolean value) { isDisabled.set(value); }
        public SimpleBooleanProperty isDisabledProperty() { return isDisabled; }

        public TotalsVw getTotals() { return totals.getValue(); }
        public void setTotals(TotalsVw value) { totals.setValue(value); }
        public SimpleObjectProperty<TotalsVw> totalsProperty() { return totals; }

        public String getTradingPair() { return getAsset() + getOperationAsset(); }
    }

    // ===== OrderVw =====
    @AllArgsConstructor
    @Builder
    public static class OrderVw {
        private final SimpleLongProperty id;
        private final SimpleStringProperty symbol;
        private final SimpleDoubleProperty price;
        private final SimpleDoubleProperty origQty;
        private final SimpleDoubleProperty executedQty;
        private final SimpleObjectProperty<OrderStatus> status;
        private final SimpleObjectProperty<OrderType> type;
        private final SimpleObjectProperty<OrderSide> side;
        private final SimpleObjectProperty<ZonedDateTime> time;
        private final SimpleObjectProperty<ZonedDateTime> updateTime;
        private final SimpleDoubleProperty gridPrice;
        private final SimpleObjectProperty<OrderVw> sellOrder;
        private final SimpleLongProperty botId;
        private final SimpleObjectProperty<Long> linkedBuyOrderId;

        public static class OrderVwBuilder {
            private final SimpleLongProperty id = new SimpleLongProperty();
            private final SimpleStringProperty symbol = new SimpleStringProperty();
            private final SimpleDoubleProperty price = new SimpleDoubleProperty();
            private final SimpleDoubleProperty origQty = new SimpleDoubleProperty();
            private final SimpleDoubleProperty executedQty = new SimpleDoubleProperty();
            private final SimpleObjectProperty<OrderStatus> status = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<OrderType> type = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<OrderSide> side = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<ZonedDateTime> time = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<ZonedDateTime> updateTime = new SimpleObjectProperty<>();
            private final SimpleDoubleProperty gridPrice = new SimpleDoubleProperty();
            private final SimpleObjectProperty<OrderVw> sellOrder = new SimpleObjectProperty<>();
            private final SimpleLongProperty botId = new SimpleLongProperty();
            private final SimpleObjectProperty<Long> linkedBuyOrderId = new SimpleObjectProperty<>();

            public OrderVw.OrderVwBuilder id(Long id) {
                this.id.setValue(id);
                return this;
            }
            public OrderVw.OrderVwBuilder symbol(String symbol) {
                this.symbol.setValue(symbol);
                return this;
            }
            public OrderVw.OrderVwBuilder price(Double price) {
                this.price.setValue(price);
                return this;
            }
            public OrderVw.OrderVwBuilder origQty(Double origQty) {
                this.origQty.setValue(origQty);
                return this;
            }
            public OrderVw.OrderVwBuilder executedQty(Double executedQty) {
                this.executedQty.setValue(executedQty);
                return this;
            }
            public OrderVw.OrderVwBuilder status(OrderStatus status) {
                this.status.setValue(status);
                return this;
            }
            public OrderVw.OrderVwBuilder type(OrderType type) {
                this.type.setValue(type);
                return this;
            }
            public OrderVw.OrderVwBuilder side(OrderSide side) {
                this.side.setValue(side);
                return this;
            }
            public OrderVw.OrderVwBuilder time(ZonedDateTime time) {
                this.time.setValue(time);
                return this;
            }
            public OrderVw.OrderVwBuilder updateTime(ZonedDateTime updateTime) {
                this.updateTime.setValue(updateTime);
                return this;
            }
            public OrderVw.OrderVwBuilder gridPrice(Double gridPrice) {
                this.gridPrice.setValue(gridPrice);
                return this;
            }
            public OrderVw.OrderVwBuilder sellOrder(OrderVw sellOrder) {
                this.sellOrder.setValue(sellOrder);
                return this;
            }
            public OrderVw.OrderVwBuilder botId(Long botId) {
                this.botId.setValue(botId);
                return this;
            }
            public OrderVw.OrderVwBuilder linkedBuyOrderId(Long linkedBuyOrderId) {
                this.linkedBuyOrderId.setValue(linkedBuyOrderId);
                return this;
            }
        }

        // Getters and Setters
        public Long getId() { return id.getValue(); }
        public void setId(Long value) { id.setValue(value); }
        public SimpleLongProperty idProperty() { return id; }

        public String getSymbol() { return symbol.getValue(); }
        public void setSymbol(String value) { symbol.setValue(value); }
        public SimpleStringProperty symbolProperty() { return symbol; }

        public Double getPrice() { return price.getValue(); }
        public void setPrice(Double value) { price.setValue(value); }
        public SimpleDoubleProperty priceProperty() { return price; }

        public Double getOrigQty() { return origQty.getValue(); }
        public void setOrigQty(Double value) { origQty.setValue(value); }
        public SimpleDoubleProperty origQtyProperty() { return origQty; }

        public Double getExecutedQty() { return executedQty.getValue(); }
        public void setExecutedQty(Double value) { executedQty.setValue(value); }
        public SimpleDoubleProperty executedQtyProperty() { return executedQty; }

        public OrderStatus getStatus() { return status.getValue(); }
        public void setStatus(OrderStatus value) { status.setValue(value); }
        public SimpleObjectProperty<OrderStatus> statusProperty() { return status; }

        public OrderType getType() { return type.getValue(); }
        public void setType(OrderType value) { type.setValue(value); }
        public SimpleObjectProperty<OrderType> typeProperty() { return type; }

        public OrderSide getSide() { return side.getValue(); }
        public void setSide(OrderSide value) { side.setValue(value); }
        public SimpleObjectProperty<OrderSide> sideProperty() { return side; }

        public ZonedDateTime getTime() { return time.getValue(); }
        public void setTime(ZonedDateTime value) { time.setValue(value); }
        public SimpleObjectProperty<ZonedDateTime> timeProperty() { return time; }

        public ZonedDateTime getUpdateTime() { return updateTime.getValue(); }
        public void setUpdateTime(ZonedDateTime value) { updateTime.setValue(value); }
        public SimpleObjectProperty<ZonedDateTime> updateTimeProperty() { return updateTime; }

        public Double getGridPrice() { return gridPrice.getValue(); }
        public void setGridPrice(Double value) { gridPrice.setValue(value); }
        public SimpleDoubleProperty gridPriceProperty() { return gridPrice; }

        public OrderVw getSellOrder() { return sellOrder.getValue(); }
        public void setSellOrder(OrderVw value) { sellOrder.setValue(value); }
        public SimpleObjectProperty<OrderVw> sellOrderProperty() { return this.sellOrder; }

        public Long getBotId() { return botId.getValue(); }
        public void setBotId(Long value) { botId.setValue(value); }
        public SimpleLongProperty botIdProperty() { return botId; }

        public Long getLinkedBuyOrderId() { return linkedBuyOrderId.getValue(); }
        public void setLinkedBuyOrderId(Long value) { linkedBuyOrderId.setValue(value); }
        public SimpleObjectProperty<Long> linkedBuyOrderIdProperty() { return linkedBuyOrderId; }
    }

    // ===== TotalsVw =====
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    public static class TotalsVw {
        private long id;
        private GridBotDb bot;
        private double totalProfit;
        private double gridProfit;
        private double floatingProfit;
    }

    // ===== TradeVw =====
    @Builder
    @AllArgsConstructor
    public static class TradeVw {
        private final SimpleStringProperty symbol;
        private final SimpleLongProperty id;
        private final SimpleObjectProperty<Long> botId;
        private final SimpleObjectProperty<Long> orderId;
        private final SimpleDoubleProperty price;
        private final SimpleDoubleProperty qty;
        private final SimpleDoubleProperty quoteQty;
        private final SimpleDoubleProperty commission;
        private final SimpleStringProperty commissionAsset;
        private final SimpleDoubleProperty convertedCommission;
        private final SimpleStringProperty convertedCommissionAsset;
        private final SimpleObjectProperty<ZonedDateTime> time;
        private final SimpleBooleanProperty isBuyer;
        private final SimpleBooleanProperty isMaker;
        private final SimpleBooleanProperty isBestMatch;
        private final SimpleLongProperty sellOrderId;

        public static class TradeVwBuilder {
            private final SimpleStringProperty symbol = new SimpleStringProperty();
            private final SimpleLongProperty id = new SimpleLongProperty();
            private final SimpleObjectProperty<Long> botId = new SimpleObjectProperty<>();
            private final SimpleObjectProperty<Long> orderId = new SimpleObjectProperty<>();
            private final SimpleDoubleProperty price = new SimpleDoubleProperty();
            private final SimpleDoubleProperty qty = new SimpleDoubleProperty();
            private final SimpleDoubleProperty quoteQty = new SimpleDoubleProperty();
            private final SimpleDoubleProperty commission = new SimpleDoubleProperty();
            private final SimpleStringProperty commissionAsset = new SimpleStringProperty();
            private final SimpleDoubleProperty convertedCommission = new SimpleDoubleProperty();
            private final SimpleStringProperty convertedCommissionAsset = new SimpleStringProperty();
            private final SimpleObjectProperty<ZonedDateTime> time = new SimpleObjectProperty<>();
            private final SimpleBooleanProperty isBuyer = new SimpleBooleanProperty();
            private final SimpleBooleanProperty isMaker = new SimpleBooleanProperty();
            private final SimpleBooleanProperty isBestMatch = new SimpleBooleanProperty();
            private final SimpleLongProperty sellOrderId = new SimpleLongProperty();

            public TradeVw.TradeVwBuilder symbol(String symbol) {
                this.symbol.setValue(symbol);
                return this;
            }

            public TradeVw.TradeVwBuilder id(Long id) {
                this.id.setValue(id);
                return this;
            }

            public TradeVw.TradeVwBuilder orderId(Long orderId) {
                this.orderId.setValue(orderId);
                return this;
            }

            public TradeVw.TradeVwBuilder botId(Long botId) {
                this.botId.setValue(botId);
                return this;
            }

            public TradeVw.TradeVwBuilder price(Double price) {
                this.price.setValue(price);
                return this;
            }

            public TradeVw.TradeVwBuilder qty(Double qty) {
                this.qty.setValue(qty);
                return this;
            }

            public TradeVw.TradeVwBuilder quoteQty(Double quoteQty) {
                this.quoteQty.setValue(quoteQty);
                return this;
            }

            public TradeVw.TradeVwBuilder commission(Double commission) {
                this.commission.setValue(commission);
                return this;
            }

            public TradeVw.TradeVwBuilder commissionAsset(String commissionAsset) {
                this.commissionAsset.setValue(commissionAsset);
                return this;
            }

            public TradeVw.TradeVwBuilder convertedCommission(Double convertedCommission) {
                this.convertedCommission.setValue(convertedCommission);
                return this;
            }

            public TradeVw.TradeVwBuilder convertedCommissionAsset(String convertedCommissionAsset) {
                this.convertedCommissionAsset.setValue(convertedCommissionAsset);
                return this;
            }

            public TradeVw.TradeVwBuilder time(ZonedDateTime time) {
                this.time.setValue(time);
                return this;
            }

            public TradeVw.TradeVwBuilder isBuyer(Boolean isBuyer) {
                this.isBuyer.setValue(isBuyer);
                return this;
            }

            public TradeVw.TradeVwBuilder isMaker(Boolean isMaker) {
                this.isMaker.setValue(isMaker);
                return this;
            }

            public TradeVw.TradeVwBuilder isBestMatch(Boolean isBestMatch) {
                this.isBestMatch.setValue(isBestMatch);
                return this;
            }

            public TradeVw.TradeVwBuilder sellOrderId(Long sellOrderId) {
                this.sellOrderId.setValue(sellOrderId);
                return this;
            }
        }

        // Getters and Setters
        public String getSymbol() { return symbol.getValue(); }
        public void setSymbol(String symbol) { this.symbol.setValue(symbol); }
        public SimpleStringProperty symbolProperty() { return symbol; }

        public Long getId() { return id.getValue(); }
        public void setId(Long id) { this.id.setValue(id); }
        public SimpleLongProperty idProperty() { return id; }

        public Long getOrderId() { return orderId.getValue(); }
        public void setOrderId(Long orderId) { this.orderId.setValue(orderId); }
        public SimpleObjectProperty<Long> orderIdProperty() { return orderId; }

        public Long getBotId() { return botId.getValue(); }
        public void setBotId(Long botId) { this.botId.setValue(botId); }
        public SimpleObjectProperty<Long> botIdProperty() { return botId; }

        public Double getPrice() { return price.getValue(); }
        public void setPrice(Double price) { this.price.setValue(price); }
        public SimpleDoubleProperty priceProperty() { return price; }

        public Double getQty() { return qty.getValue(); }
        public void setQty(Double qty) { this.qty.setValue(qty); }
        public SimpleDoubleProperty qtyProperty() { return qty; }

        public Double getQuoteQty() { return quoteQty.getValue(); }
        public void setQuoteQty(Double quoteQty) { this.quoteQty.setValue(quoteQty); }
        public SimpleDoubleProperty quoteQtyProperty() { return quoteQty; }

        public Double getCommission() { return commission.getValue(); }
        public void setCommission(Double commission) { this.commission.setValue(commission); }
        public SimpleDoubleProperty commissionProperty() { return commission; }

        public String getCommissionAsset() { return commissionAsset.getValue(); }
        public void setCommissionAsset(String commissionAsset) { this.commissionAsset.setValue(commissionAsset); }
        public SimpleStringProperty commissionAssetProperty() { return commissionAsset; }

        public Double getConvertedCommission() { return convertedCommission.getValue(); }
        public void setConvertedCommission(Double convertedCommission) { this.convertedCommission.setValue(convertedCommission); }
        public SimpleDoubleProperty convertedCommissionProperty() { return convertedCommission; }

        public String getConvertedCommissionAsset() { return convertedCommissionAsset.getValue(); }
        public void setConvertedCommissionAsset(String convertedCommissionAsset) { this.convertedCommissionAsset.setValue(convertedCommissionAsset); }
        public SimpleStringProperty convertedCommissionAssetProperty() { return convertedCommissionAsset; }

        public ZonedDateTime getTime() { return time.getValue(); }
        public void setTime(ZonedDateTime commissionAsset) { this.time.setValue(commissionAsset); }
        public SimpleObjectProperty<ZonedDateTime> timeProperty() { return time; }

        public Boolean getIsBuyer() { return isBuyer.getValue(); }
        public void setIsBuyer(Boolean isBuyer) { this.isBuyer.setValue(isBuyer); }
        public SimpleBooleanProperty isBuyerProperty() { return isBuyer; }

        public Boolean getIsMaker() { return isMaker.getValue(); }
        public void setIsMaker(Boolean isMaker) { this.isMaker.setValue(isMaker); }
        public SimpleBooleanProperty isMakerProperty() { return isMaker; }

        public Boolean getIsBestMatch() { return isBestMatch.getValue(); }
        public void setIsBestMatch(Boolean isBestMatch) { this.isBestMatch.setValue(isBestMatch); }
        public SimpleBooleanProperty isBestMatchProperty() { return isBestMatch; }

        public Long getSellOrderId() { return sellOrderId.getValue(); }
        public void setSellOrderId(Long sellOrderId) { this.sellOrderId.setValue(sellOrderId); }
        public SimpleLongProperty sellOrderId() { return sellOrderId; }
    }

    // ===== StatisticVw =====
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    public static class StatisticVw {
        private Long id;
        private Long botId;
        private String tradePairs;
        private String priceRange;
        private Double investmentSum;
        private Integer gridCount;
        private java.time.Instant createDate;
        private java.time.Instant resetDate;
        private Double totalProfit;
        private Double gridProfit;
        
        // Исправленный метод для совместимости с JavaFX Properties
        public LongProperty getIdProperty() {
            return new SimpleLongProperty(id);
        }
    }
}