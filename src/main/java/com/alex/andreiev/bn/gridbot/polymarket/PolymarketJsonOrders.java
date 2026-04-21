package com.alex.andreiev.bn.gridbot.polymarket;

import com.fasterxml.jackson.databind.JsonNode;
import modules.TradeModule.Order;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;

import java.math.BigInteger;
import java.time.Instant;

/** Maps Polymarket CLOB JSON to existing {@link Order} view-model. */
public final class PolymarketJsonOrders {
    private PolymarketJsonOrders() {}

    public static long syntheticIdFromClob(String clobOrderId) {
        try {
            String h = clobOrderId.startsWith("0x") ? clobOrderId.substring(2) : clobOrderId;
            if (h.length() > 24) {
                h = h.substring(0, 24);
            }
            BigInteger bi = new BigInteger(h, 16);
            long v = bi.longValue();
            if (v == 0) {
                v = Math.abs(clobOrderId.hashCode());
            }
            return v > 0 ? v : -v;
        } catch (Exception e) {
            return Math.abs(clobOrderId.hashCode());
        }
    }

    public static Order fromClobOrderJson(JsonNode n, String tokenId) {
        String oid = text(n, "id", "orderID", "order_id");
        double price = d(n, "price");
        String sideStr = text(n, "side").toUpperCase();
        OrderSide side = sideStr.startsWith("S") ? OrderSide.SELL : OrderSide.BUY;
        String st = text(n, "status").toLowerCase();
        OrderStatus status = mapStatus(st);
        double orig = d(n, "original_size", "originalSize", "size");
        double matched = d(n, "size_matched", "sizeMatched", "filled");
        if (orig <= 0 && matched > 0) {
            orig = matched;
        }
        double executed = matched;
        return Order.builder()
            .orderId(syntheticIdFromClob(oid))
            .symbol(tokenId)
            .price(price)
            .origQty(orig)
            .executedQty(executed)
            .status(status)
            .type(OrderType.LIMIT)
            .side(side)
            .time(Instant.now())
            .updateTime(Instant.now())
            .build();
    }

    public static String extractClobOrderId(JsonNode postResponse) {
        JsonNode r = postResponse.path("response");
        if (r.isMissingNode()) {
            r = postResponse;
        }
        return text(r, "orderID", "orderId", "order_id", "id");
    }

    private static OrderStatus mapStatus(String st) {
        return switch (st) {
            case "live", "open", "pending" -> OrderStatus.NEW;
            case "matched", "filled" -> OrderStatus.FILLED;
            case "cancelled", "canceled" -> OrderStatus.CANCELED;
            case "partially_filled" -> OrderStatus.PARTIALLY_FILLED;
            default -> OrderStatus.NEW;
        };
    }

    private static String text(JsonNode n, String... keys) {
        for (String k : keys) {
            if (n.has(k) && !n.get(k).isNull()) {
                return n.get(k).asText("");
            }
        }
        return "";
    }

    private static double d(JsonNode n, String... keys) {
        for (String k : keys) {
            if (n.has(k) && !n.get(k).isNull()) {
                return n.get(k).asDouble(0);
            }
        }
        return 0;
    }
}
