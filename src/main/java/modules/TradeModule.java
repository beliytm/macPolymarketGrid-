//src/main/java/com/alex/andreiev/bn/gridbot/modules/TradeModule.java
package modules;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Модуль для работы с торговыми операциями и связанными данными
 */
public class TradeModule {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Order {
        private String symbol;
        private long orderId;
        private String orderListId;
        private String clientOrderId;
        private double price;
        private double origQty;
        private double executedQty;
        private double cummulativeQuoteQty;
        private OrderStatus status;
        private String timeInForce;
        private OrderType type;
        private OrderSide side;
        private Instant time;
        private Instant updateTime;
        private double stopPrice;
        private double icebergQty;
        private double origQuoteOrderQty;
        private Boolean isWorking;
        private Instant workingTime;
        private TradePreventionMode selfTradePreventionMode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Trade {
        private String symbol;
        private long id;
        private long orderId;
        private int orderListId;
        private double price;
        private double qty;
        private double quoteQty;
        private double commission;
        private String commissionAsset;
        private Instant time;
        private Boolean isBuyer;
        private Boolean isMaker;
        private Boolean isBestMatch;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AccountInfo {
        private double makerCommission;
        private double takerCommission;
        private double buyerCommission;
        private double sellerCommission;
        private CommissionRates commissionRates;
        private boolean canTrade;
        private boolean canWithdraw;
        private boolean canDeposit;
        private boolean brokered;
        private boolean requireSelfTradePrevention;
        private boolean preventSor;
        private Instant updateTime;
        private AccountType accountType;
        private List<Balance> balances;
        private Set<AccountPermission> permissions;

        public Optional<Balance> getBalance(String asset) {
            return balances.stream()
                .filter(b -> b.getAsset().equals(asset))
                .findAny();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Balance {
        private String asset;
        private double free;
        private double locked;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommissionRates {
        private double maker;
        private double taker;
        private double buyer;
        private double seller;
    }

    // Перечисления
    public enum OrderSide {
        SELL,
        BUY
    }

    public enum OrderStatus {
        NEW,
        PARTIALLY_FILLED,
        FILLED,
        CANCELED,
        PENDING_CANCEL,
        REJECTED,
        EXPIRED,
        EXPIRED_IN_MATCH
    }

    public enum OrderType {
        LIMIT,
        LIMIT_MAKER,
        MARKET,
        STOP_LOSS,
        STOP_LOSS_LIMIT,
        TAKE_PROFIT,
        TAKE_PROFIT_LIMIT
    }

    public enum TradePreventionMode {
        NONE,
        EXPIRE_TAKER,
        EXPIRE_MAKER,
        EXPIRE_BOTH,
        DECREMENT
    }

    public enum AccountType {
        SPOT,
        MARGIN
    }

    public enum AccountPermission {
        SPOT,
        MARGIN,
        TRD_GRP_072,
        FUTURES,
        TRD_GRP_098
    }
}