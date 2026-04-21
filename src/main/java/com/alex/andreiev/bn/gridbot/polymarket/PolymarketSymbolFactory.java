package com.alex.andreiev.bn.gridbot.polymarket;

import modules.FilterModule.Filter;
import modules.FilterModule.LotSizeFilter;
import modules.FilterModule.NotionalFilter;
import modules.FilterModule.PriceFilter;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderType;

import java.util.ArrayList;
import java.util.List;

/** Builds a {@link Symbol} compatible with {@link modules.TradingUtilsModule} for Polymarket ticks. */
public final class PolymarketSymbolFactory {
    private PolymarketSymbolFactory() {}

    public static Symbol forTickSize(String tickSizeStr) {
        double tick = Double.parseDouble(tickSizeStr);
        int priceDecimals = Math.max(0, (int) Math.ceil(-Math.log10(tick)));
        var priceFilter = new PriceFilter();
        priceFilter.setMinPrice(tick);
        priceFilter.setMaxPrice(1.0 - tick);
        priceFilter.setTickSize(tick);

        var lot = new LotSizeFilter();
        lot.setMinQty(0.01);
        lot.setMaxQty(1_000_000.0);
        lot.setStepSize(0.01);

        var notional = new NotionalFilter();
        notional.setMinNotional(1.0);

        List<Filter> filters = new ArrayList<>();
        filters.add(priceFilter);
        filters.add(lot);
        filters.add(notional);

        return Symbol.builder()
            .symbol("POLY-USDC")
            .baseAsset("OUTCOME")
            .quoteAsset("USDC")
            .baseAssetPrecision(6)
            .quotePrecision(priceDecimals)
            .quoteAssetPrecision(priceDecimals)
            .orderTypes(List.of(OrderType.LIMIT, OrderType.LIMIT_MAKER))
            .filters(filters)
            .build();
    }
}
