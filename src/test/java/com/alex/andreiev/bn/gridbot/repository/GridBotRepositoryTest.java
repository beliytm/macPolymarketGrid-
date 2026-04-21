package com.alex.andreiev.bn.gridbot.repository;

import com.alex.andreiev.bn.gridbot.DataProvider;
import com.alex.andreiev.bn.gridbot.DbTest;
import modules.ModelDbModule.TradeDb;
import org.junit.jupiter.api.Test;

import static modules.MathUtilsModule.getDecimal;
import static org.junit.jupiter.api.Assertions.*;

class GridBotRepositoryTest extends DbTest {
    @Test
    void findAllBots() {
        var expectedList = DataProvider.getGridBotDbList();
        expectedList.forEach(gridBotRepository::save);
        var actualList = gridBotRepository.findAllBots();
        assertEquals(expectedList.size(), actualList.size());
        assertEquals(expectedList.get(0).getOperationAsset(), actualList.get(0).getOperationAsset());
        assertEquals(expectedList.get(1).getOperationAsset(), actualList.get(1).getOperationAsset());
    }

    @Test
    void findActiveBots() {
        var expectedList = DataProvider.getGridBotDbList();
        expectedList.get(1).setIsDisabled(true);
        expectedList.forEach(gridBotRepository::save);
        var actualList = gridBotRepository.findActiveBots();
        assertEquals(1, actualList.size());
        assertEquals(expectedList.getFirst().getOperationAsset(), actualList.getFirst().getOperationAsset());
    }

    @Test
    void findDisabledBots() {
        var expectedList = DataProvider.getGridBotDbList();
        expectedList.getFirst().setIsDisabled(true);
        expectedList.forEach(gridBotRepository::save);
        var actualList = gridBotRepository.findDisabledBots();
        assertEquals(1, actualList.size());
        assertEquals(expectedList.getFirst().getOperationAsset(), actualList.getFirst().getOperationAsset());
    }

    @Test
    void delete() {
        var botList = DataProvider.getGridBotDbList();
        botList = botList.stream().map(gridBotRepository::save).toList();
        assertFalse(gridBotRepository.findAllBots().isEmpty(), "Db is empty.");
        botList.forEach(gridBotRepository::delete);
        assertTrue(gridBotRepository.findAllBots().isEmpty(), "Db is not empty after bot removing");
    }

    @Test
    void deleteBot() {
        var bot1 = DataProvider.getGridBotDbList().getFirst();
        var bot2 = DataProvider.getGridBotDbList().get(1);
        gridBotRepository.save(bot1);
        gridBotRepository.save(bot2);

        var order0 = DataProvider.getOrderDbList().getFirst();
        order0.setGridBot(bot1);
        var order1 = DataProvider.getOrderDbList().get(1);
        order1.setGridBot(bot1);
        var order2 = DataProvider.getOrderDbList().get(2);
        order2.setGridBot(bot2);
        orderRepository.save(order0);
        orderRepository.save(order1);
        orderRepository.save(order2);

        var trade1 = DataProvider.getTradeDbList().getFirst();
        trade1.setOrderId(order1.getId());
        var trade2 = DataProvider.getTradeDbList().getFirst();
        trade2.setOrderId(order2.getId());
        tradeRepository.save(trade1);
        tradeRepository.save(trade2);

        gridBotRepository.deleteBot(bot1.getId());

        var actualTrades = tradeRepository.findAll();
        assertEquals(1, actualTrades.size());
        assertEquals(trade2.getId(), actualTrades.getFirst().getId());

        var actualOrders = orderRepository.findAll();
        assertEquals(1, actualOrders.size());
        assertEquals(order2.getId(), actualOrders.getFirst().getId());

        var actualBots = gridBotRepository.findAllBots();
        assertEquals(1, actualBots.size());
        assertEquals(bot2.getId(), actualBots.getFirst().getId());
    }

    @Test
    void disableBot() {
        var expectedBot = DataProvider.getGridBotDbList().getFirst();
        expectedBot.setIsDisabled(false);
        gridBotRepository.save(expectedBot);
        gridBotRepository.disableBot(expectedBot);
        var actualBot = gridBotRepository.findDisabledBots().getFirst();
        assertEquals(expectedBot.getId(), actualBot.getId());
        assertTrue(actualBot.isDisabled);
        assertNotNull(actualBot.getDisablingDate());
    }

    @Test
    void getGridProfit() {
        var trade1 = TradeDb.builder()
            .id(1L)
            .orderId(1L)
            .symbol("BTCUSDT")
            .quoteQty(10.10)
            .qty(2d)
            .convertedCommission(0.01)
            .sellOrderId(2L)
            .isBuyer(true)
            .price(456.1)
            .botId(1L)
            .build();
        trade1 = tradeRepository.save(trade1);

        var trade2 = TradeDb.builder()
            .id(2L)
            .orderId(2L)
            .symbol("BTCUSDT")
            .qty(2d)
            .quoteQty(11.10)
            .convertedCommission(0.02)
            .sellOrderId(null)
            .isBuyer(false)
            .botId(1L)
            .price(456.1)
            .build();
        trade2 = tradeRepository.save(trade2);

        var expectedResult = getDecimal(trade2.getQuoteQty())
            .subtract(getDecimal(trade2.getConvertedCommission()))
            .subtract(getDecimal(trade1.getQuoteQty()))
            .subtract(getDecimal(trade1.getConvertedCommission()));

        var actualResult = gridBotRepository.getGridProfit(1);
        assertEquals(expectedResult.doubleValue(), actualResult);
    }

}