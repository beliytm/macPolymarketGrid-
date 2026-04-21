//src/main/java/com/alex/andreiev/bn/gridbot/modules/ModelDbModule.java
package modules;

import jakarta.persistence.*;
import lombok.*;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Модуль для всех DB entity классов
 */
public class ModelDbModule {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Entity(name = "application_properties")
    @Table(name = "application_properties", indexes = {
        @Index(columnList = "property_name", name = "application_properties_name_indx")
    })
    public static class ApplicationProp {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "property_name", nullable = false)
        private String propertyName;
        private String value;
    }

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Entity(name = "bots")
    public static class GridBotDb {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false)
        private String asset;

        @Column(name = "operation_asset", nullable = false)
        private String operationAsset;

        @Column(name = "start_price", nullable = false)
        private Double startPrice;

        @Column(name = "end_price", nullable = false)
        private Double endPrice;

        @Column(name = "investment_sum", nullable = false)
        private Double investmentSum;

        @Column(name = "grid_count", nullable = false)
        private Integer gridsCount;

        @Column(name = "creation_date", nullable = false)
        private Instant creationDate;

        @Column(name = "disabling_date")
        private Instant disablingDate;

        @Column(name = "is_disabled")
        public Boolean isDisabled;

        @Column(name = "grid_levels", columnDefinition = "TEXT")
        private String serializedGridLevels;

        @Column(name = "current_generation")
        private Integer currentGeneration;

        /** Polymarket CLOB YES outcome token id (null = legacy rows). */
        @Column(name = "clob_yes_token_id")
        private String clobYesTokenId;

        @Column(name = "clob_no_token_id")
        private String clobNoTokenId;

        @Column(name = "clob_tick_size")
        private String clobTickSize;

        @Column(name = "clob_neg_risk")
        private Boolean clobNegRisk;

        /** Равномерный шаг цены между уровнями; иначе геометрическая прогрессия (коэффициент в UI). */
        @Column(name = "linear_grid")
        private Boolean linearGrid;

        /** Одинаковая сумма USDC на каждый уровень (инвестиции ÷ grid count); иначе пиковое распределение. */
        @Column(name = "uniform_investment")
        private Boolean uniformInvestment;

        @OneToMany(fetch = FetchType.LAZY, mappedBy = "gridBot", cascade = CascadeType.PERSIST)
        private List<OrderDb> orders;

        @OneToOne(fetch = FetchType.EAGER, mappedBy = "bot", cascade = CascadeType.PERSIST)
        private TotalsDb totals;

        public String getTradingPair() {
            return getAsset() + getOperationAsset();
        }

        public boolean isPolymarket() {
            return clobYesTokenId != null && !clobYesTokenId.isBlank()
                && clobNoTokenId != null && !clobNoTokenId.isBlank();
        }
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Getter
    @Setter
    public static class GridProfitPair {
        private Double gridPrice;
        private Double total;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Entity(name = "orders")
    @Table(indexes = {
        @Index(name = "orders_bot_id_idx", columnList = "bot_id"),
        @Index(name = "orders_grid_price_idx", columnList = "grid_price"),
    })
    public static class OrderDb {
        @Id
        @Column(name = "id", nullable = false)
        private Long id;

        @Column(nullable = false)
        private String symbol;

        @Column(nullable = false)
        private Double price;

        @Column(name = "orig_qty", nullable = false)
        private Double origQty;

        @Column(name = "executed_qty", nullable = false)
        private Double executedQty;

        @Column(nullable = false)
        @Enumerated(EnumType.STRING)
        private OrderStatus status;

        @Column(nullable = false)
        @Enumerated(EnumType.STRING)
        private OrderType type;

        @Column(nullable = false)
        @Enumerated(EnumType.STRING)
        private OrderSide side;

        private Instant time;

        @Column(name = "update_time")
        private Instant updateTime;

        @Column(name = "grid_price", nullable = false)
        private Double gridPrice;

        @Column(name = "grid_buy_price")
        private Double gridBuyPrice;

        @Column(name = "order_generation")
        private Integer orderGeneration;

        @Column(name = "linked_buy_order_id")
        private Long linkedBuyOrderId;

        @ManyToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "sell_order_id")
        private OrderDb sellOrder;

        @ManyToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "bot_id")
        private GridBotDb gridBot;

        /** Polymarket CLOB order hash (0x…); optional for legacy Binance rows. */
        @Column(name = "clob_order_id")
        private String clobOrderId;

        public void merge(OrderDb order) {
            executedQty = order.getExecutedQty();
            status = order.getStatus();
            updateTime = order.getUpdateTime();
            sellOrder = order.getSellOrder();
        }

        public String toString() {
            return "OrderDb(id=" + this.getId() + ", symbol=" + this.getSymbol() + ", price=" + this.getPrice() +
                ", origQty=" + this.getOrigQty() + ", executedQty=" + this.getExecutedQty() +
                ", status=" + this.getStatus() + ", type=" + this.getType() + ", side=" + this.getSide() +
                ", time=" + this.getTime() + ", updateTime=" + this.getUpdateTime() +
                ", gridPrice=" + this.getGridPrice() +
                ", gridBotId=" + (this.getGridBot() != null ? this.getGridBot().getId().toString() : "") + ")";
        }
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    @Entity(name = "totals")
    public static class TotalsDb {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "bot_id")
        private GridBotDb bot;

        @Column(name = "total_profit")
        private Double totalProfit;

        @Column(name = "grid_profit")
        private Double gridProfit;

        @Column(name = "floating_profit")
        private Double floatingProfit;
    }

    @Getter
        @Setter
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @ToString
        @Entity(name = "statistics")
        @Table(indexes = {
            @Index(name = "statistics_bot_id_idx", columnList = "bot_id"),
            @Index(name = "statistics_reset_date_idx", columnList = "reset_date")
        })
        public static class StatisticDb {
            @Id
            @GeneratedValue(strategy = GenerationType.IDENTITY)
            private Long id;

            @Column(name = "bot_id", nullable = false)
            private Long botId;

            @Column(name = "trade_pairs", nullable = false)
            private String tradePairs;

            @Column(name = "price_range", nullable = false)
            private String priceRange;

            @Column(name = "investment_sum", nullable = false)
            private Double investmentSum;

            @Column(name = "grid_count", nullable = false)
            private Integer gridCount;

            @Column(name = "create_date", nullable = false)
            private Instant createDate;

            @Column(name = "reset_date", nullable = false)
            private Instant resetDate;

            @Column(name = "total_profit")
            private Double totalProfit;

            @Column(name = "grid_profit")
            private Double gridProfit;
        }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    @Entity(name = "trades")
    @Table(indexes = {
        @Index(name = "trades_bot_id_idx", columnList = "bot_id"),
        @Index(name = "trades_order_id_idx", columnList = "order_id"),
        @Index(name = "trades_sell_order_id_idx", columnList = "sell_order_id")
    })
    public static class TradeDb {

        @Id
        private Long id;

        @Column(name = "bot_id")
        private Long botId;

        @Column(nullable = false)
        private String symbol;

        @Column(name = "order_id", nullable = false)
        private Long orderId;

        @Column(nullable = false)
        private Double price;

        @Column(nullable = false)
        private Double qty;

        @Column(name = "quote_qty", nullable = false)
        private Double quoteQty;

        private Double commission;

        @Column(name = "commission_asset")
        private String commissionAsset;

        @Column(name = "converted_commission")
        private Double convertedCommission;

        @Column(name = "converted_commission_asset")
        private String convertedCommissionAsset;

        private Instant time;

        @Column(name = "is_buyer", nullable = false)
        private Boolean isBuyer;

        @Column(name = "is_maker")
        private Boolean isMaker;

        @Column(name = "is_best_match")
        private Boolean isBestMatch;

        @Column(name = "sell_order_id")
        private Long sellOrderId;
    }
}