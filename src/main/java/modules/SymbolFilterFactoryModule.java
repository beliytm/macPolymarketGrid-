//src/main/java/com/alex/andreiev/bn/gridbot/modules/SymbolFilterFactoryModule.java
package modules;

import java.util.Map;

import modules.FilterModule.Filter;
import modules.FilterModule.FilterType;
import modules.FilterModule.IcebergPartsFilter;
import modules.FilterModule.LotSizeFilter;
import modules.FilterModule.MarketLotSizeFilter;
import modules.FilterModule.MaxNumAlgoOrdersFilter;
import modules.FilterModule.MaxNumOrdersFilter;
import modules.FilterModule.MaxNumOrderListsFilter;
import modules.FilterModule.MaxPositionFilter;
import modules.FilterModule.MinNotionalFilter;
import modules.FilterModule.NotionalFilter;
import modules.FilterModule.PercentPriceBySideFilter;
import modules.FilterModule.PriceFilter;
import modules.FilterModule.TrailingDeltaFilter;
import modules.FilterModule.MaxNumOrderAmendsFilter;

public class SymbolFilterFactoryModule {
    public static Filter getFilter(Map<String, String> map) {
        var filterType = FilterType.valueOf(map.get("filterType"));
        Filter filter;
        switch (filterType) {
            case PRICE_FILTER -> filter = PriceFilter.getFilterFromMap(map);
            case PERCENT_PRICE_BY_SIDE -> filter = PercentPriceBySideFilter.getFilterFromMap(map);
            case MAX_NUM_ALGO_ORDERS -> filter = MaxNumAlgoOrdersFilter.getFilterFromMap(map);
            case MARKET_LOT_SIZE -> filter = MarketLotSizeFilter.getFilterFromMap(map);
            case MAX_NUM_ORDERS -> filter = MaxNumOrdersFilter.getFilterFromMap(map);
            case TRAILING_DELTA -> filter = TrailingDeltaFilter.getFilterFromMap(map);
            case MIN_NOTIONAL -> filter = MinNotionalFilter.getFilterFromMap(map);
            case NOTIONAL -> filter = NotionalFilter.getFilterFromMap(map);
            case LOT_SIZE -> filter = LotSizeFilter.getFilterFromMap(map);
            case ICEBERG_PARTS -> filter = IcebergPartsFilter.getFilterFromMap(map);
            case MAX_POSITION -> filter = MaxPositionFilter.getFilterFromMap(map);
            case MAX_NUM_ORDER_LISTS -> filter = MaxNumOrderListsFilter.getFilterFromMap(map);
            case MAX_NUM_ORDER_AMENDS -> filter = MaxNumOrderAmendsFilter.getFilterFromMap(map);
            default -> throw new SymbolFilterNotFoundExceptionModule(filterType);
            
        }
        return filter;
    }
}