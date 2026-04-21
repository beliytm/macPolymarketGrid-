//src/main/java/com/alex/andreiev/bn/gridbot/modules/FilterModule.java
package modules;

import java.util.Map;

/**
 * Модуль для всех Filter классов и связанных компонентов
 */
public class FilterModule {
    
    // Базовый абстрактный класс Filter
    public static abstract class Filter {
        // Пустой базовый класс для всех фильтров
    }
    
    // Enum типов фильтров
    public enum FilterType {
        PRICE_FILTER,
        LOT_SIZE,
        MIN_NOTIONAL,
        NOTIONAL,
        ICEBERG_PARTS,
        MARKET_LOT_SIZE,
        TRAILING_DELTA,
        PERCENT_PRICE_BY_SIDE,
        MAX_NUM_ORDERS,
        MAX_NUM_ALGO_ORDERS,
        MAX_POSITION,
        MAX_NUM_ORDER_LISTS,
        MAX_NUM_ORDER_AMENDS
    }
    
    // IcebergPartsFilter
    public static class IcebergPartsFilter extends Filter {
        private double limit;
        
        public IcebergPartsFilter() {}
        
        public IcebergPartsFilter(double limit) {
            this.limit = limit;
        }
        
        public double getLimit() { return limit; }
        public void setLimit(double limit) { this.limit = limit; }
        
        public static IcebergPartsFilter getFilterFromMap(Map<String, String> map) {
            var limit = Double.parseDouble(map.get("limit"));
            return new IcebergPartsFilter(limit);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            IcebergPartsFilter that = (IcebergPartsFilter) obj;
            return Double.compare(that.limit, limit) == 0;
        }
        
        @Override
        public int hashCode() {
            return Double.hashCode(limit);
        }
    }
    
    // LotSizeFilter
    public static class LotSizeFilter extends Filter {
        private double minQty;
        private double maxQty;
        private double stepSize;
        
        public LotSizeFilter() {}
        
        public LotSizeFilter(double minQty, double maxQty, double stepSize) {
            this.minQty = minQty;
            this.maxQty = maxQty;
            this.stepSize = stepSize;
        }
        
        public double getMinQty() { return minQty; }
        public void setMinQty(double minQty) { this.minQty = minQty; }
        
        public double getMaxQty() { return maxQty; }
        public void setMaxQty(double maxQty) { this.maxQty = maxQty; }
        
        public double getStepSize() { return stepSize; }
        public void setStepSize(double stepSize) { this.stepSize = stepSize; }
        
        public static LotSizeFilter getFilterFromMap(Map<String, String> map) {
            var minQty = Double.parseDouble(map.get("minQty"));
            var maxQty = Double.parseDouble(map.get("maxQty"));
            var stepSize = Double.parseDouble(map.get("stepSize"));
            return new LotSizeFilter(minQty, maxQty, stepSize);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            LotSizeFilter that = (LotSizeFilter) obj;
            return Double.compare(that.minQty, minQty) == 0 &&
                   Double.compare(that.maxQty, maxQty) == 0 &&
                   Double.compare(that.stepSize, stepSize) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minQty, maxQty, stepSize);
        }
    }
    
    // MarketLotSizeFilter
    public static class MarketLotSizeFilter extends Filter {
        private double minQty;
        private double maxQty;
        private double stepSize;
        
        public MarketLotSizeFilter() {}
        
        public MarketLotSizeFilter(double minQty, double maxQty, double stepSize) {
            this.minQty = minQty;
            this.maxQty = maxQty;
            this.stepSize = stepSize;
        }
        
        public double getMinQty() { return minQty; }
        public void setMinQty(double minQty) { this.minQty = minQty; }
        
        public double getMaxQty() { return maxQty; }
        public void setMaxQty(double maxQty) { this.maxQty = maxQty; }
        
        public double getStepSize() { return stepSize; }
        public void setStepSize(double stepSize) { this.stepSize = stepSize; }
        
        public static MarketLotSizeFilter getFilterFromMap(Map<String, String> map) {
            var minQty = Double.parseDouble(map.get("minQty"));
            var maxQty = Double.parseDouble(map.get("maxQty"));
            var stepSize = Double.parseDouble(map.get("stepSize"));
            return new MarketLotSizeFilter(minQty, maxQty, stepSize);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MarketLotSizeFilter that = (MarketLotSizeFilter) obj;
            return Double.compare(that.minQty, minQty) == 0 &&
                   Double.compare(that.maxQty, maxQty) == 0 &&
                   Double.compare(that.stepSize, stepSize) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minQty, maxQty, stepSize);
        }
    }
    
    // MaxNumAlgoOrdersFilter
    public static class MaxNumAlgoOrdersFilter extends Filter {
        private int maxNumAlgoOrders;
        
        public MaxNumAlgoOrdersFilter() {}
        
        public MaxNumAlgoOrdersFilter(int maxNumAlgoOrders) {
            this.maxNumAlgoOrders = maxNumAlgoOrders;
        }
        
        public int getMaxNumAlgoOrders() { return maxNumAlgoOrders; }
        public void setMaxNumAlgoOrders(int maxNumAlgoOrders) { this.maxNumAlgoOrders = maxNumAlgoOrders; }
        
        public static MaxNumAlgoOrdersFilter getFilterFromMap(Map<String, String> map) {
            var maxNumAlgoOrders = Integer.parseInt(map.get("maxNumAlgoOrders"));
            return new MaxNumAlgoOrdersFilter(maxNumAlgoOrders);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MaxNumAlgoOrdersFilter that = (MaxNumAlgoOrdersFilter) obj;
            return maxNumAlgoOrders == that.maxNumAlgoOrders;
        }
        
        @Override
        public int hashCode() {
            return Integer.hashCode(maxNumAlgoOrders);
        }
    }
    
    // MaxNumOrdersFilter
    public static class MaxNumOrdersFilter extends Filter {
        private int maxNumOrders;
        
        public MaxNumOrdersFilter() {}
        
        public MaxNumOrdersFilter(int maxNumOrders) {
            this.maxNumOrders = maxNumOrders;
        }
        
        public int getMaxNumOrders() { return maxNumOrders; }
        public void setMaxNumOrders(int maxNumOrders) { this.maxNumOrders = maxNumOrders; }
        
        public static MaxNumOrdersFilter getFilterFromMap(Map<String, String> map) {
            var maxNumOrders = Integer.parseInt(map.get("maxNumOrders"));
            return new MaxNumOrdersFilter(maxNumOrders);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MaxNumOrdersFilter that = (MaxNumOrdersFilter) obj;
            return maxNumOrders == that.maxNumOrders;
        }
        
        @Override
        public int hashCode() {
            return Integer.hashCode(maxNumOrders);
        }
    }
    
    // MaxPositionFilter
    public static class MaxPositionFilter extends Filter {
        private double maxPosition;
        
        public MaxPositionFilter() {}
        
        public MaxPositionFilter(double maxPosition) {
            this.maxPosition = maxPosition;
        }
        
        public double getMaxPosition() { return maxPosition; }
        public void setMaxPosition(double maxPosition) { this.maxPosition = maxPosition; }
        
        public static MaxPositionFilter getFilterFromMap(Map<String, String> map) {
            var maxPosition = Double.parseDouble(map.get("maxPosition"));
            return new MaxPositionFilter(maxPosition);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MaxPositionFilter that = (MaxPositionFilter) obj;
            return Double.compare(that.maxPosition, maxPosition) == 0;
        }
        
        @Override
        public int hashCode() {
            return Double.hashCode(maxPosition);
        }
    }
    
    // MinNotionalFilter
    public static class MinNotionalFilter extends Filter {
        private double minNotional;
        private boolean applyToMarket;
        private double avgPriceMins;
        
        public MinNotionalFilter() {}
        
        public MinNotionalFilter(double minNotional, boolean applyToMarket, double avgPriceMins) {
            this.minNotional = minNotional;
            this.applyToMarket = applyToMarket;
            this.avgPriceMins = avgPriceMins;
        }
        
        public double getMinNotional() { return minNotional; }
        public void setMinNotional(double minNotional) { this.minNotional = minNotional; }
        
        public boolean isApplyToMarket() { return applyToMarket; }
        public void setApplyToMarket(boolean applyToMarket) { this.applyToMarket = applyToMarket; }
        
        public double getAvgPriceMins() { return avgPriceMins; }
        public void setAvgPriceMins(double avgPriceMins) { this.avgPriceMins = avgPriceMins; }
        
        public static MinNotionalFilter getFilterFromMap(Map<String, String> map) {
            var minNotional = Double.parseDouble(map.get("minNotional"));
            var applyToMarket = Boolean.parseBoolean(map.get("applyToMarket"));
            var avgPriceMins = Double.parseDouble(map.get("avgPriceMins"));
            return new MinNotionalFilter(minNotional, applyToMarket, avgPriceMins);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MinNotionalFilter that = (MinNotionalFilter) obj;
            return Double.compare(that.minNotional, minNotional) == 0 &&
                   applyToMarket == that.applyToMarket &&
                   Double.compare(that.avgPriceMins, avgPriceMins) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minNotional, applyToMarket, avgPriceMins);
        }
    }
    
    // NotionalFilter
    public static class NotionalFilter extends Filter {
        private double minNotional;
        private boolean applyMinToMarket;
        private double maxNotional;
        private boolean applyMaxToMarket;
        private double avgPriceMins;
        
        public NotionalFilter() {}
        
        public NotionalFilter(double minNotional, boolean applyMinToMarket, double maxNotional, 
                             boolean applyMaxToMarket, double avgPriceMins) {
            this.minNotional = minNotional;
            this.applyMinToMarket = applyMinToMarket;
            this.maxNotional = maxNotional;
            this.applyMaxToMarket = applyMaxToMarket;
            this.avgPriceMins = avgPriceMins;
        }
        
        public double getMinNotional() { return minNotional; }
        public void setMinNotional(double minNotional) { this.minNotional = minNotional; }
        
        public boolean isApplyMinToMarket() { return applyMinToMarket; }
        public void setApplyMinToMarket(boolean applyMinToMarket) { this.applyMinToMarket = applyMinToMarket; }
        
        public double getMaxNotional() { return maxNotional; }
        public void setMaxNotional(double maxNotional) { this.maxNotional = maxNotional; }
        
        public boolean isApplyMaxToMarket() { return applyMaxToMarket; }
        public void setApplyMaxToMarket(boolean applyMaxToMarket) { this.applyMaxToMarket = applyMaxToMarket; }
        
        public double getAvgPriceMins() { return avgPriceMins; }
        public void setAvgPriceMins(double avgPriceMins) { this.avgPriceMins = avgPriceMins; }
        
        public static NotionalFilter getFilterFromMap(Map<String, String> map) {
            var minNotional = Double.parseDouble(map.get("minNotional"));
            var applyMinToMarket = Boolean.parseBoolean(map.get("applyMinToMarket"));
            var maxNotional = Double.parseDouble(map.get("maxNotional"));
            var applyMaxToMarket = Boolean.parseBoolean(map.get("applyMaxToMarket"));
            var avgPriceMins = Double.parseDouble(map.get("avgPriceMins"));
            return new NotionalFilter(minNotional, applyMinToMarket, maxNotional, applyMaxToMarket, avgPriceMins);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            NotionalFilter that = (NotionalFilter) obj;
            return Double.compare(that.minNotional, minNotional) == 0 &&
                   applyMinToMarket == that.applyMinToMarket &&
                   Double.compare(that.maxNotional, maxNotional) == 0 &&
                   applyMaxToMarket == that.applyMaxToMarket &&
                   Double.compare(that.avgPriceMins, avgPriceMins) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minNotional, applyMinToMarket, maxNotional, applyMaxToMarket, avgPriceMins);
        }
    }
    
    // PercentPriceBySideFilter
    public static class PercentPriceBySideFilter extends Filter {
        private double bidMultiplierUp;
        private double bidMultiplierDown;
        private double askMultiplierUp;
        private double askMultiplierDown;
        private double avgPriceMins;
        
        public PercentPriceBySideFilter() {}
        
        public PercentPriceBySideFilter(double bidMultiplierUp, double bidMultiplierDown, 
                                       double askMultiplierUp, double askMultiplierDown, double avgPriceMins) {
            this.bidMultiplierUp = bidMultiplierUp;
            this.bidMultiplierDown = bidMultiplierDown;
            this.askMultiplierUp = askMultiplierUp;
            this.askMultiplierDown = askMultiplierDown;
            this.avgPriceMins = avgPriceMins;
        }
        
        public double getBidMultiplierUp() { return bidMultiplierUp; }
        public void setBidMultiplierUp(double bidMultiplierUp) { this.bidMultiplierUp = bidMultiplierUp; }
        
        public double getBidMultiplierDown() { return bidMultiplierDown; }
        public void setBidMultiplierDown(double bidMultiplierDown) { this.bidMultiplierDown = bidMultiplierDown; }
        
        public double getAskMultiplierUp() { return askMultiplierUp; }
        public void setAskMultiplierUp(double askMultiplierUp) { this.askMultiplierUp = askMultiplierUp; }
        
        public double getAskMultiplierDown() { return askMultiplierDown; }
        public void setAskMultiplierDown(double askMultiplierDown) { this.askMultiplierDown = askMultiplierDown; }
        
        public double getAvgPriceMins() { return avgPriceMins; }
        public void setAvgPriceMins(double avgPriceMins) { this.avgPriceMins = avgPriceMins; }
        
        public static PercentPriceBySideFilter getFilterFromMap(Map<String, String> map) {
            var bidMultiplierUp = Double.parseDouble(map.get("bidMultiplierUp"));
            var bidMultiplierDown = Double.parseDouble(map.get("bidMultiplierDown"));
            var askMultiplierUp = Double.parseDouble(map.get("askMultiplierUp"));
            var askMultiplierDown = Double.parseDouble(map.get("askMultiplierDown"));
            var avgPriceMins = Double.parseDouble(map.get("avgPriceMins"));
            return new PercentPriceBySideFilter(bidMultiplierUp, bidMultiplierDown, askMultiplierUp,
                    askMultiplierDown, avgPriceMins);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            PercentPriceBySideFilter that = (PercentPriceBySideFilter) obj;
            return Double.compare(that.bidMultiplierUp, bidMultiplierUp) == 0 &&
                   Double.compare(that.bidMultiplierDown, bidMultiplierDown) == 0 &&
                   Double.compare(that.askMultiplierUp, askMultiplierUp) == 0 &&
                   Double.compare(that.askMultiplierDown, askMultiplierDown) == 0 &&
                   Double.compare(that.avgPriceMins, avgPriceMins) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(bidMultiplierUp, bidMultiplierDown, askMultiplierUp, askMultiplierDown, avgPriceMins);
        }
    }
    
    // PriceFilter
    public static class PriceFilter extends Filter {
        private double minPrice;
        private double maxPrice;
        private double tickSize;
        
        public PriceFilter() {}
        
        public PriceFilter(double minPrice, double maxPrice, double tickSize) {
            this.minPrice = minPrice;
            this.maxPrice = maxPrice;
            this.tickSize = tickSize;
        }
        
        public double getMinPrice() { return minPrice; }
        public void setMinPrice(double minPrice) { this.minPrice = minPrice; }
        
        public double getMaxPrice() { return maxPrice; }
        public void setMaxPrice(double maxPrice) { this.maxPrice = maxPrice; }
        
        public double getTickSize() { return tickSize; }
        public void setTickSize(double tickSize) { this.tickSize = tickSize; }
        
        public static PriceFilter getFilterFromMap(Map<String, String> map) {
            var minPrice = Double.parseDouble(map.get("minPrice"));
            var maxPrice = Double.parseDouble(map.get("maxPrice"));
            var tickSize = Double.parseDouble(map.get("tickSize"));
            return new PriceFilter(minPrice, maxPrice, tickSize);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            PriceFilter that = (PriceFilter) obj;
            return Double.compare(that.minPrice, minPrice) == 0 &&
                   Double.compare(that.maxPrice, maxPrice) == 0 &&
                   Double.compare(that.tickSize, tickSize) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minPrice, maxPrice, tickSize);
        }
    }
    
    // TrailingDeltaFilter
    public static class TrailingDeltaFilter extends Filter {
        private double minTrailingAboveDelta;
        private double maxTrailingAboveDelta;
        private double minTrailingBelowDelta;
        private double maxTrailingBelowDelta;
        
        public TrailingDeltaFilter() {}
        
        public TrailingDeltaFilter(double minTrailingAboveDelta, double maxTrailingAboveDelta,
                                  double minTrailingBelowDelta, double maxTrailingBelowDelta) {
            this.minTrailingAboveDelta = minTrailingAboveDelta;
            this.maxTrailingAboveDelta = maxTrailingAboveDelta;
            this.minTrailingBelowDelta = minTrailingBelowDelta;
            this.maxTrailingBelowDelta = maxTrailingBelowDelta;
        }
        
        public double getMinTrailingAboveDelta() { return minTrailingAboveDelta; }
        public void setMinTrailingAboveDelta(double minTrailingAboveDelta) { this.minTrailingAboveDelta = minTrailingAboveDelta; }
        
        public double getMaxTrailingAboveDelta() { return maxTrailingAboveDelta; }
        public void setMaxTrailingAboveDelta(double maxTrailingAboveDelta) { this.maxTrailingAboveDelta = maxTrailingAboveDelta; }
        
        public double getMinTrailingBelowDelta() { return minTrailingBelowDelta; }
        public void setMinTrailingBelowDelta(double minTrailingBelowDelta) { this.minTrailingBelowDelta = minTrailingBelowDelta; }
        
        public double getMaxTrailingBelowDelta() { return maxTrailingBelowDelta; }
        public void setMaxTrailingBelowDelta(double maxTrailingBelowDelta) { this.maxTrailingBelowDelta = maxTrailingBelowDelta; }
        
        public static TrailingDeltaFilter getFilterFromMap(Map<String, String> map) {
            var minTrailingAboveDelta = Double.parseDouble(map.get("minTrailingAboveDelta"));
            var maxTrailingAboveDelta = Double.parseDouble(map.get("maxTrailingAboveDelta"));
            var minTrailingBelowDelta = Double.parseDouble(map.get("minTrailingBelowDelta"));
            var maxTrailingBelowDelta = Double.parseDouble(map.get("maxTrailingBelowDelta"));
            return new TrailingDeltaFilter(minTrailingAboveDelta, maxTrailingAboveDelta, minTrailingBelowDelta,
                    maxTrailingBelowDelta);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            TrailingDeltaFilter that = (TrailingDeltaFilter) obj;
            return Double.compare(that.minTrailingAboveDelta, minTrailingAboveDelta) == 0 &&
                   Double.compare(that.maxTrailingAboveDelta, maxTrailingAboveDelta) == 0 &&
                   Double.compare(that.minTrailingBelowDelta, minTrailingBelowDelta) == 0 &&
                   Double.compare(that.maxTrailingBelowDelta, maxTrailingBelowDelta) == 0;
        }
        
        @Override
        public int hashCode() {
            return java.util.Objects.hash(minTrailingAboveDelta, maxTrailingAboveDelta, minTrailingBelowDelta, maxTrailingBelowDelta);
        }
    }

    // MaxNumOrderListsFilter
    public static class MaxNumOrderListsFilter extends Filter {
        private int maxNumOrderLists;
        
        public MaxNumOrderListsFilter() {}
        
        public MaxNumOrderListsFilter(int maxNumOrderLists) {
            this.maxNumOrderLists = maxNumOrderLists;
        }
        
        public int getMaxNumOrderLists() { return maxNumOrderLists; }
        public void setMaxNumOrderLists(int maxNumOrderLists) { this.maxNumOrderLists = maxNumOrderLists; }
        
        public static MaxNumOrderListsFilter getFilterFromMap(Map<String, String> map) {
            var maxNumOrderLists = Integer.parseInt(map.get("maxNumOrderLists"));
            return new MaxNumOrderListsFilter(maxNumOrderLists);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MaxNumOrderListsFilter that = (MaxNumOrderListsFilter) obj;
            return maxNumOrderLists == that.maxNumOrderLists;
        }
        
        @Override
        public int hashCode() {
            return Integer.hashCode(maxNumOrderLists);
        }
    }

    // MaxNumOrderAmendsFilter
    public static class MaxNumOrderAmendsFilter extends Filter {
        private int maxNumOrderAmends;
        
        public MaxNumOrderAmendsFilter() {}
        
        public MaxNumOrderAmendsFilter(int maxNumOrderAmends) {
            this.maxNumOrderAmends = maxNumOrderAmends;
        }
        
        public int getMaxNumOrderAmends() { return maxNumOrderAmends; }
        public void setMaxNumOrderAmends(int maxNumOrderAmends) { this.maxNumOrderAmends = maxNumOrderAmends; }
        
        public static MaxNumOrderAmendsFilter getFilterFromMap(Map<String, String> map) {
            var maxNumOrderAmends = Integer.parseInt(map.get("maxNumOrderAmends"));
            return new MaxNumOrderAmendsFilter(maxNumOrderAmends);
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            MaxNumOrderAmendsFilter that = (MaxNumOrderAmendsFilter) obj;
            return maxNumOrderAmends == that.maxNumOrderAmends;
        }
        
        @Override
        public int hashCode() {
            return Integer.hashCode(maxNumOrderAmends);
        }
    }
}