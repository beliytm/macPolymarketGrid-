package com.alex.andreiev.bn.gridbot;

import modules.SymbolModule.Symbol;
import modules.SymbolModule.SymbolStatus;
import modules.TradeModule;

import modules.FilterModule.*;
import modules.TradeModule.*;
import modules.ModelDbModule.*;
import modules.ViewModule.GridBotVw;
import modules.ViewModule.OrderVw;
import com.google.common.collect.Lists;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static modules.SymbolModule.SymbolPermission.*;
import static modules.TradeModule.TradePreventionMode.*;

public class DataProvider {

    private static final String BN_API_KEY_PATH = "/api_key";
    private static final String BN_SECRET_KEY_PATH = "/secret_key";

    public static String getBinanceApiKeyPath() {
        return Objects.requireNonNull(DataProvider.class.getResource(BN_API_KEY_PATH)).getPath();
    }

    public static String getBinanceSecretKeyPath() {
        return Objects.requireNonNull(DataProvider.class.getResource(BN_SECRET_KEY_PATH)).getPath();
    }

    public static List<GridBotDb> getGridBotDbList() {
        return List.of(
            GridBotDb.builder()
                .id(1L)
                .asset("USDT")
                .operationAsset("AXS")
                .startPrice(5d)
                .endPrice(10d)
                .gridsCount(5)
                .creationDate(Instant.now())
                .isDisabled(false)
                .investmentSum(12.45)
                .orders(Lists.newArrayList())
                .build(),
            GridBotDb.builder()
                .id(2L)
                .asset("USDT")
                .operationAsset("BTC")
                .startPrice(19000d)
                .endPrice(20000d)
                .gridsCount(10)
                .investmentSum(67d)
                .creationDate(Instant.now())
                .isDisabled(false)
                .orders(Lists.newArrayList())
                .build()
        );
    }

    public static List<OrderDb> getOrderDbList() {
        return List.of(
            OrderDb.builder()
                .symbol("USDTAXS")
                .id(123L)
                .price(8d)
                .origQty(10d)
                .executedQty(10d)
                .status(OrderStatus.NEW)
                .type(OrderType.LIMIT)
                .side(OrderSide.BUY)
                .time(Instant.now())
                .updateTime(Instant.now())
                .gridPrice(8d)
                .build(),
            OrderDb.builder()
                .symbol("USDTBTC")
                .id(777L)
                .price(40000.123400000)
                .origQty(1d)
                .executedQty(1d)
                .status(OrderStatus.NEW)
                .type(OrderType.LIMIT)
                .side(OrderSide.SELL)
                .time(Instant.now())
                .gridPrice(40000.13)
                .updateTime(Instant.now())
                .build(),
            OrderDb.builder()
                .symbol("USDTLTC")
                .id(111L)
                .price(100d)
                .origQty(2.23)
                .executedQty(50d)
                .status(OrderStatus.NEW)
                .type(OrderType.LIMIT)
                .side(OrderSide.SELL)
                .time(Instant.now())
                .updateTime(Instant.now())
                .gridPrice(100d)
                .build()
        );
    }

    public static GridBotVw getGridBotVw() {
        return GridBotVw.builder()
            .id(1L)
            .asset("USDT")
            .operationAsset("AXS")
            .startPrice(5d)
            .endPrice(10d)
            .gridsCount(5)
            .creationDate(Instant.now().atZone(ZoneId.systemDefault()))
            .isDisabled(false)
            .investmentSum(12.45)
            .build();
    }

    public static OrderVw getOrderVw() {
        return OrderVw.builder()
            .symbol("USDTAXS")
            .id(123L)
            .price(8d)
            .origQty(10d)
            .executedQty(10d)
            .status(OrderStatus.NEW)
            .type(OrderType.LIMIT)
            .side(OrderSide.BUY)
            .time(Instant.now().atZone(ZoneId.systemDefault()))
            .updateTime(Instant.now().atZone(ZoneId.systemDefault()))
            .gridPrice(8d)
            .build();
    }

    public static Order getOrder() {
        return TradeModule.Order.builder()
            .symbol("USDTAXS")
            .orderId(123L)
            .orderListId("123456")
            .clientOrderId("clientId")
            .price(8d)
            .origQty(10d)
            .executedQty(10d)
            .cummulativeQuoteQty(123456.4)
            .status(OrderStatus.NEW)
            .timeInForce("GTC")
            .type(OrderType.LIMIT)
            .side(OrderSide.BUY)
            .time(Instant.now())
            .updateTime(Instant.now())
            .stopPrice(456789d)
            .icebergQty(76431.789)
            .origQuoteOrderQty(789456.124)
            .isWorking(true)
            .workingTime(Instant.now())
            .selfTradePreventionMode(TradePreventionMode.NONE)
            .build();
    }

    public static List<Trade> getTradeList() {
        return List.of(
            Trade.builder()
                .id(1)
                .orderId(123)
                .orderListId(12345)
                .qty(2.5632)
                .quoteQty(123.234)
                .price(356235.25)
                .symbol("AXS")
                .time(Instant.now())
                .commission(1)
                .commissionAsset("BNB")
                .isBuyer(true)
                .isBestMatch(true)
                .isMaker(true)
                .build(),
            Trade.builder()
                .id(2)
                .orderId(789)
                .orderListId(456)
                .qty(2.5632)
                .quoteQty(789.234)
                .price(444.25)
                .symbol("BTC")
                .time(Instant.now())
                .commission(12.32)
                .commissionAsset("")
                .isBuyer(true)
                .isBestMatch(true)
                .isMaker(true)
                .build()
        );
    }

    public static List<TradeDb> getTradeDbList() {
        return List.of(
            TradeDb.builder()
                .id(1L)
                .orderId(1L)
                .qty(2.5632)
                .quoteQty(123.234)
                .price(356235.25)
                .symbol("AXS")
                .time(Instant.now())
                .commission(1d)
                .commissionAsset("BNB")
                .isBuyer(true)
                .isBestMatch(true)
                .isMaker(true)
                .build(),
            TradeDb.builder()
                .id(2L)
                .orderId(2L)
                .qty(789.0025)
                .quoteQty(123.234)
                .price(356235.25)
                .symbol("BTC")
                .time(Instant.now())
                .commission(0.1)
                .commissionAsset("BNB")
                .isBuyer(true)
                .isBestMatch(true)
                .isMaker(true)
                .build()
        );
    }

    public static List<TotalsDb> getTotalsDbList() {
        return List.of(
            TotalsDb.builder()
                .totalProfit(20d)
                .gridProfit(15d)
                .build(),
            TotalsDb.builder()
                .totalProfit(30d)
                .gridProfit(20d)
                .build(),
            TotalsDb.builder()
                .totalProfit(45.456)
                .gridProfit(789.4)
                .build()
        );
    }

    public static List<ApplicationProp> getAppPropertyList() {
        return List.of(
            ApplicationProp.builder()
                .propertyName("binance_api_key")
                .value("test_api_key")
                .build(),
            ApplicationProp.builder()
                .propertyName("binance_secret_key")
                .value("test_secret_key")
                .build()
        );
    }

    public static Symbol getSymbol() {
        return Symbol.builder()
            .symbol("AXSUSDT")
            .status(SymbolStatus.TRADING)
            .baseAsset("AXS")
            .baseAssetPrecision(8)
            .quoteAsset("USDT")
            .quotePrecision(8)
            .quoteAssetPrecision(8)
            .baseCommissionPrecision(8)
            .quoteCommissionPrecision(8)
            .orderTypes(List.of(
                OrderType.LIMIT_MAKER, OrderType.MARKET,
                OrderType.STOP_LOSS_LIMIT, OrderType.TAKE_PROFIT_LIMIT
            ))
            .icebergAllowed(true)
            .ocoAllowed(true)
            .quoteOrderQtyMarketAllowed(true)
            .allowTrailingStop(true)
            .cancelReplaceAllowed(true)
            .isSpotTradingAllowed(true)
            .isMarginTradingAllowed(true)
            .filters(List.of(
                new PriceFilter(0.01000000, 1000.00000000, 0.01000000),
                new LotSizeFilter(0.01000000, 900000.00000000, 0.01000000),
                new IcebergPartsFilter(10),
                new MarketLotSizeFilter(0.00000000, 53264.84225941, 0.00000000),
                new TrailingDeltaFilter(10, 2000, 10, 2000),
                new PercentPriceBySideFilter(5, 0.2, 5, 0.2, 5),
                new NotionalFilter(5.00000000, true, 9000000.00000000, false, 5),
                new MaxNumOrdersFilter(200),
                new MaxNumAlgoOrdersFilter(5)
            ))
            .permissions(Set.of(
                SPOT,
                MARGIN,
                TRD_GRP_004,
                TRD_GRP_005,
                TRD_GRP_006,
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
                TRD_GRP_025
            ))
            .defaultSelfTradePreventionMode(EXPIRE_MAKER)
            .allowedSelfTradePreventionModes(Set.of(
                EXPIRE_TAKER,
                EXPIRE_MAKER,
                EXPIRE_BOTH
            ))
            .build();
    }

}
