//src/main/java/com/alex/andreiev/bn/gridbot/modules/SymbolModule.java
package modules;

import modules.FilterModule.*;
import modules.TradeModule.OrderType;
import modules.TradeModule.TradePreventionMode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Модуль для работы с торговыми символами и связанными данными
 */
public class SymbolModule {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Symbol {
        private String symbol;
        private SymbolStatus status;
        private String baseAsset;
        private int baseAssetPrecision;
        private String quoteAsset;
        private int quotePrecision;
        private int quoteAssetPrecision;
        private int baseCommissionPrecision;
        private int quoteCommissionPrecision;
        private List<OrderType> orderTypes;
        private boolean icebergAllowed;
        private boolean ocoAllowed;
        private boolean quoteOrderQtyMarketAllowed;
        private boolean allowTrailingStop;
        private boolean cancelReplaceAllowed;
        @JsonProperty("isSpotTradingAllowed")
        private boolean isSpotTradingAllowed;
        @JsonProperty("isMarginTradingAllowed")
        private boolean isMarginTradingAllowed;
        private boolean otoAllowed;
        private List<Filter> filters;
        private Set<SymbolPermission> permissions;
        private TradePreventionMode defaultSelfTradePreventionMode;
        private Set<TradePreventionMode> allowedSelfTradePreventionModes;

        @JsonSetter("filters")
        public void setFilters(List<Map<String, String>> filters) {
            this.filters = new ArrayList<>();
            filters.forEach(f -> this.filters.add(SymbolFilterFactoryModule.getFilter(f)));
        }

        public LotSizeFilter getLotSizeFilter() {
            for (var f: filters) {
                if (f instanceof LotSizeFilter) {
                    return (LotSizeFilter) f;
                }
            }
            throw new SymbolFilterNotFoundExceptionModule(FilterType.LOT_SIZE);
        }

        public NotionalFilter getNotionalFilter() {
            for (var f: filters) {
                if (f instanceof NotionalFilter) {
                    return (NotionalFilter) f;
                }
            }
            throw new SymbolFilterNotFoundExceptionModule(FilterType.LOT_SIZE);
        }

        public PriceFilter getPriceFilter() {
            for (var f: filters) {
                if (f instanceof PriceFilter) {
                    return (PriceFilter) f;
                }
            }
            throw new SymbolFilterNotFoundExceptionModule(FilterType.PRICE_FILTER);
        }
    }

    public enum SymbolStatus {
        TRADING,
        BREAK,
    }

    public enum SymbolPermission {
        SPOT,
        MARGIN,
        LEVERAGED,
        TRD_GRP_001,
        TRD_GRP_002,
        TRD_GRP_003,
        TRD_GRP_004,
        TRD_GRP_005,
        TRD_GRP_006,
        TRD_GRP_007,
        TRD_GRP_008,
        TRD_GRP_009,
        TRD_GRP_010,
        TRD_GRP_011,
        TRD_GRP_012,
        TRD_GRP_013,
        TRD_GRP_014,
        TRD_GRP_015,
        TRD_GRP_016,
        TRD_GRP_017,
        TRD_GRP_018,
        TRD_GRP_019,
        TRD_GRP_020,
        TRD_GRP_021,
        TRD_GRP_022,
        TRD_GRP_023,
        TRD_GRP_024,
        TRD_GRP_025,
        TRD_GRP_026,
        TRD_GRP_098 // JUP
    }

    @Setter
    @Getter
    public static class Ticker {
        private String symbol;
        private double price;
    }
}