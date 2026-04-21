//src/main/java/com/alex/andreiev/bn/gridbot/modules/ExchangeInfoModule.java
package modules;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * Модуль для работы с информацией о бирже и связанными данными
 */
public class ExchangeInfoModule {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExchangeInfo {
        private String timezone;
        private Instant serverTime;
        private List<RateLimit> rateLimits;
        private List<ExchangeFilter> exchangeFilters;
        private List<modules.SymbolModule.Symbol> symbols;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RateLimit {
        private RateLimitType rateLimitType;
        private Interval interval;
        private int intervalNum;
        private int limit;
    }

    @Data
    @Builder
    @AllArgsConstructor
    public static class ExchangeFilter {
        // Базовый класс для фильтров биржи
    }

    public enum Interval {
        SECOND,
        MINUTE,
        HOUR,
        DAY
    }

    public enum RateLimitType {
        REQUEST_WEIGHT,
        ORDERS,
        RAW_REQUESTS
    }
}