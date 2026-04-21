package com.alex.andreiev.bn.gridbot.repository;

import com.alex.andreiev.bn.gridbot.DataProvider;
import com.alex.andreiev.bn.gridbot.DbTest;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import modules.TradeModule.OrderType;
import modules.ModelDbModule.OrderDb;
import modules.ModelDbModule.TradeDb;
import org.junit.jupiter.api.Test;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class TradeRepositoryTest extends DbTest {

    @Test
    void findAll() {
        var expectedList = DataProvider.getTradeDbList();
        expectedList = expectedList.stream().map(t -> tradeRepository.save(t)).toList();
        var actualList = tradeRepository.findAll();
        assertEquals(expectedList.size(), actualList.size());
        assertEquals(expectedList.get(0).getId(), actualList.get(0).getId());
        assertEquals(expectedList.get(1).getId(), actualList.get(1).getId());
    }

    @Test
    void findByOrderId() {
        var tradeList = DataProvider.getTradeDbList();
        assertTrue(tradeList.size() > 1);
        var firstTrade = tradeList.getFirst();
        var secondTrade = tradeList.get(1);

        assertNotEquals(firstTrade.getOrderId(), secondTrade.getOrderId());

        tradeList.forEach(t -> tradeRepository.save(t));
        var actualTrades = tradeRepository.findByOrderId(secondTrade.getId());
        assertEquals(1, actualTrades.size());
        assertEquals(secondTrade.getId(), actualTrades.getFirst().getId());


    }

    @Test
    void delete() {
        var tradeList = DataProvider.getTradeDbList();
        tradeList = tradeList.stream().map(tradeRepository::save).toList();
        assertFalse(tradeRepository.findAll().isEmpty(), "Db is empty.");
        tradeList.forEach(tradeRepository::delete);
        assertTrue(tradeRepository.findAll().isEmpty(), "Db is not empty after bot removing");
    }

    @Test
    void getProfitWithNotClosedTrades() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        gridBotRepository.save(bot);

        var orderList = DataProvider.getOrderDbList();
        orderList.getFirst().setGridBot(bot);
        orderList = orderList.stream().map(orderRepository::save).toList();

        var trade = DataProvider.getTradeDbList().getFirst();
        trade.setId(1L);
        trade.setBotId(bot.getId());
        trade.setIsBuyer(true);
        trade.setQuoteQty(100*3d);
        trade.setOrderId(orderList.getFirst().getId());
        tradeRepository.save(trade);

        trade = DataProvider.getTradeDbList().getFirst();
        trade.setId(2L);
        trade.setBotId(bot.getId());
        trade.setIsBuyer(false);
        trade.setQuoteQty(100d);
        trade.setOrderId(orderList.getFirst().getId());
        tradeRepository.save(trade);

        trade = DataProvider.getTradeDbList().getFirst();
        trade.setId(3L);
        trade.setIsBuyer(false);
        trade.setQuoteQty(100d);
        trade.setOrderId(orderList.getFirst().getId() * 2);
        tradeRepository.save(trade);

        var profit = tradeRepository.getProfitWithNotClosedTrades(bot.getId());
        assertEquals(200, profit);
    }

    @Test
    void saveAll() {
        var trade = DataProvider.getTradeDbList();
        tradeRepository.saveAll(trade);

        var actualTrade = tradeRepository.findAll();
        assertEquals(trade.size(), actualTrade.size());
        for (var i = 0; i < trade.size(); i++) {
            assertEquals(trade.get(i).getId(), actualTrade.get(i).getId());
        }
    }

    @Test
    void getTradesSortedByIsBuyerAndTime() {
        var bot1 = DataProvider.getGridBotDbList().getFirst();
        var bot2 = DataProvider.getGridBotDbList().get(1);
        gridBotRepository.save(bot1);
        gridBotRepository.save(bot2);

        var t = Instant.now();

        var order2 = OrderDb.builder()
            .id(2L)
            .symbol("BTCUSDT")
            .side(OrderSide.SELL)
            .time(t)
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .gridBot(bot1)
            .build();
        order2 = orderRepository.save(order2);
        var trade2 = TradeDb.builder()
            .id(2L)
            .symbol("BTCUSDT")
            .price(50500.45d)
            .qty(2d)
            .quoteQty(110000.90d)
            .isBuyer(false)
            .commissionAsset("BNB")
            .commission(1.3d)
            .time(t)
            .orderId(2L)
            .botId(bot1.getId())
            .build();
        trade2 = tradeRepository.save(trade2);


        var order1 = OrderDb.builder()
            .id(1L)
            .symbol("BTCUSDT")
            .side(OrderSide.BUY)
            .time(t.minusSeconds(30))
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .sellOrder(order2)
            .gridBot(bot1)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order1 = orderRepository.save(order1);
        var trade1 = TradeDb.builder()
            .id(1L)
            .symbol("BTCUSDT")
            .price(45000d)
            .qty(2d)
            .quoteQty(90000d)
            .isBuyer(true)
            .commissionAsset("BNB")
            .commission(1d)
            .time(t.minusSeconds(30))
            .orderId(order1.getId())
            .sellOrderId(order2.getId())
            .botId(bot1.getId())
            .build();
        tradeRepository.save(trade1);


        var order4 = OrderDb.builder()
            .id(4L)
            .symbol("BTCUSDT")
            .side(OrderSide.BUY)
            .time(t.plusSeconds(130))
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .gridBot(bot1)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order4 = orderRepository.save(order4);
        var trade4 = TradeDb.builder()
            .id(4L)
            .symbol("BTCUSDT")
            .price(52000d)
            .qty(1d)
            .quoteQty(52000d)
            .isBuyer(true)
            .commissionAsset("BNB")
            .commission(0.5d)
            .time(t.plusSeconds(130))
            .orderId(order4.getId())
            .botId(bot1.getId())
            .build();
        trade4 = tradeRepository.save(trade4);
        var trade3 = TradeDb.builder()
            .id(3L)
            .symbol("BTCUSDT")
            .price(52000d)
            .qty(1d)
            .quoteQty(52000d)
            .isBuyer(true)
            .commissionAsset("BNB")
            .commission(0.5d)
            .time(t.plusSeconds(140))
            .orderId(order4.getId())
            .botId(bot1.getId())
            .build();
        trade3 = tradeRepository.save(trade3);


        var order58 = OrderDb.builder()
            .id(58L)
            .symbol("BTCUSDT")
            .side(OrderSide.SELL)
            .time(t.plusSeconds(230))
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .gridBot(bot1)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order58 = orderRepository.save(order58);
        var order56 = OrderDb.builder()
            .id(56L)
            .symbol("BTCUSDT")
            .side(OrderSide.BUY)
            .time(t.plusSeconds(230))
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .sellOrder(order58)
            .gridBot(bot1)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order56 = orderRepository.save(order56);
        var trade56 = TradeDb.builder()
            .id(56L)
            .symbol("BTCUSDT")
            .price(45000d)
            .qty(2d)
            .quoteQty(90000d)
            .isBuyer(true)
            .commissionAsset("BNB")
            .commission(1d)
            .time(t.plusSeconds(250))
            .orderId(order56.getId())
            .sellOrderId(order58.getId())
            .botId(bot1.getId())
            .build();
        trade56 = tradeRepository.save(trade56);


        var order6 = OrderDb.builder()
            .id(6L)
            .symbol("BTCUSDT")
            .side(OrderSide.SELL)
            .time(Instant.now())
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .gridBot(bot2)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order6 = orderRepository.save(order6);
        var order5 = OrderDb.builder()
            .id(5L)
            .symbol("BTCUSDT")
            .side(OrderSide.BUY)
            .time(Instant.now())
            .status(OrderStatus.FILLED)
            .type(OrderType.LIMIT_MAKER)
            .sellOrder(order6)
            .gridBot(bot2)
            .price(123.12)
            .origQty(1d)
            .executedQty(1234d)
            .gridPrice(123d)
            .build();
        order5 = orderRepository.save(order5);
        var trade5 = TradeDb.builder()
            .id(5L)
            .symbol("BTCUSDT")
            .price(50000.45d)
            .qty(2d)
            .quoteQty(100000.90d)
            .isBuyer(true)
            .commissionAsset("BNB")
            .commission(1.2d)
            .time(Instant.parse("2024-01-01T18:35:24Z"))
            .orderId(order5.getId())
            .sellOrderId(order6.getId())
            .botId(bot2.getId())
            .build();
        tradeRepository.save(trade5);

        var actualList = tradeRepository.getTradesSortedByIsBuyerAndTime(bot1.getId(), 1, 10);

        assertEquals(trade56.getId(), actualList.getFirst().getId());
        assertEquals(trade3.getId(), actualList.get(1).getId());
        assertEquals(trade4.getId(), actualList.get(2).getId());
        assertEquals(trade1.getId(), actualList.get(3).getId());
        assertEquals(trade2.getId(), actualList.get(4).getId());
    }
}