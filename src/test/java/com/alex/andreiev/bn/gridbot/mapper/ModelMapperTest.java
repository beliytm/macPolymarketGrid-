package com.alex.andreiev.bn.gridbot.mapper;

import com.alex.andreiev.bn.gridbot.DataProvider;
import modules.TradeModule.Order;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.ViewModule.GridBotVw;
import modules.ViewModule.OrderVw;
import modules.ModelMapperModule;
import javafx.collections.FXCollections;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelMapperModuleTest {

    final ModelMapperModule modelMapperModule = Mappers.getMapper(ModelMapperModule.class);

    @Test
    void convertBnOrderToDBOrder() {
        var order = DataProvider.getOrder();
        var dbOrder = modelMapperModule.convertBnOrderToDBOrder(order);
        checkOrderDb(order, dbOrder);
    }

    @Test
    void BotViewToBotDb() {
        var botView = DataProvider.getGridBotVw();
        var botDb = modelMapperModule.convertGridBotViewToGridBotDb(botView);
        checkGridBotDb(botView, botDb);
    }

    @Test
    void BotDbToBotView() {
        var botDb = DataProvider.getGridBotDbList().getFirst();
        var orders = DataProvider.getOrderDbList();
        botDb.setOrders(orders);
        orders.forEach(o -> o.setGridBot(botDb));

        var botVw = modelMapperModule.convertGridBotDbToGridBotView(botDb);
        checkGridBotView(botDb, botVw);
    }

    @Test
    void OrderViewToOrderDb() {
        var orderView = DataProvider.getOrderVw();
        var sellOrder = DataProvider.getOrderVw();

        var gridBot = DataProvider.getGridBotVw();
        orderView.setBotId(gridBot.getId());
        orderView.setSellOrder(sellOrder);

        var orderDb = modelMapperModule.convertOrderViewToOrderDb(orderView);
        checkOrderDb(orderView, orderDb);
    }

    @Test
    void orderDbToOrderVw() {
        var orderDb = DataProvider.getOrderDbList().getFirst();
        var sellOrder = DataProvider.getOrderDbList().get(1);

        var gridBot = DataProvider.getGridBotDbList().getFirst();
        gridBot.setOrders(List.of(orderDb));
        orderDb.setGridBot(gridBot);
        orderDb.setSellOrder(sellOrder);
        sellOrder.setGridBot(gridBot);

        var orderView = modelMapperModule.convertOrderDbToOrderView(orderDb);
        checkOrderVw(orderDb, orderView);
    }

    @Test
    void convertTradeToTradeDb() {
        var trade = DataProvider.getTradeList().getFirst();
        var dbTrade = modelMapperModule.convertTradeToTradeDb(trade);
        assertEquals(trade.getId(), dbTrade.getId());
        assertEquals(trade.getSymbol(), dbTrade.getSymbol());
        assertEquals(trade.getPrice(), dbTrade.getPrice());
        assertEquals(trade.getQty(), dbTrade.getQty());
        assertEquals(trade.getQuoteQty(), dbTrade.getQuoteQty());
        assertEquals(trade.getCommission(), dbTrade.getCommission());
        assertEquals(trade.getTime(), dbTrade.getTime());
        assertEquals(trade.getIsBuyer(), dbTrade.getIsBuyer());
        assertEquals(trade.getIsMaker(), dbTrade.getIsMaker());
        assertEquals(trade.getIsBestMatch(), dbTrade.getIsBestMatch());
    }

    @Test
    void convertTradeDbToTradeView() {
        var tradeDb = DataProvider.getTradeDbList().getFirst();
        var tradeView = modelMapperModule.convertTradeDbToTradeView(tradeDb);
        assertEquals(tradeDb.getId(), tradeView.getId());
        assertEquals(tradeDb.getSymbol(), tradeView.getSymbol());
        assertEquals(tradeDb.getPrice(), tradeView.getPrice());
        assertEquals(tradeDb.getQty(), tradeView.getQty());
        assertEquals(tradeDb.getQuoteQty(), tradeView.getQuoteQty());
        assertEquals(tradeDb.getCommission(), tradeView.getCommission());
        assertEquals(tradeDb.getTime(), tradeView.getTime().toInstant());
        assertEquals(tradeDb.getIsBuyer(), tradeView.getIsBuyer());
        assertEquals(tradeDb.getIsMaker(), tradeView.getIsMaker());
        assertEquals(tradeDb.getIsBestMatch(), tradeView.getIsBestMatch());
        assertEquals(tradeDb.getOrderId(), tradeView.getOrderId());
    }

    private void checkGridBotDb(GridBotVw expectedBotVw, GridBotDb actualBotDb) {
        if (expectedBotVw == null) {
            assertNull(actualBotDb);
            return;
        }

        assertEquals(expectedBotVw.getId(), actualBotDb.getId());
        assertEquals(expectedBotVw.getAsset(), actualBotDb.getAsset());
        assertEquals(expectedBotVw.getOperationAsset(), actualBotDb.getOperationAsset());
        assertEquals(expectedBotVw.getStartPrice(), actualBotDb.getStartPrice());
        assertEquals(expectedBotVw.getEndPrice(), actualBotDb.getEndPrice());
        assertEquals(expectedBotVw.getInvestmentSum(), actualBotDb.getInvestmentSum());
        assertEquals(expectedBotVw.getGridsCount(), actualBotDb.getGridsCount());
        assertEquals(expectedBotVw.getCreationDate().toInstant(), actualBotDb.getCreationDate());
        if (expectedBotVw.getDisablingDate() == null) {
            assertNull(actualBotDb.getDisablingDate());
        } else {
            assertEquals(expectedBotVw.getDisablingDate().toInstant(), actualBotDb.getDisablingDate());
        }
        assertEquals(expectedBotVw.getIsDisabled(), actualBotDb.isDisabled);

        assertNull(actualBotDb.getOrders());
    }

    private void checkOrderDb(OrderVw expectedOrder, OrderDb actualOrder) {
        if (expectedOrder == null) {
            assertNull(actualOrder);
            return;
        }
        assertEquals(expectedOrder.getId(), actualOrder.getId());
        assertEquals(expectedOrder.getSymbol(), actualOrder.getSymbol());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());
        assertEquals(expectedOrder.getOrigQty(), actualOrder.getOrigQty());
        assertEquals(expectedOrder.getExecutedQty(), actualOrder.getExecutedQty());
        assertEquals(expectedOrder.getStatus(), actualOrder.getStatus());
        assertEquals(expectedOrder.getType(), actualOrder.getType());
        assertEquals(expectedOrder.getSide(), actualOrder.getSide());
        assertEquals(expectedOrder.getTime().toInstant(), actualOrder.getTime());
        assertEquals(expectedOrder.getUpdateTime().toInstant(), actualOrder.getUpdateTime());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());

        checkOrderDb(expectedOrder.getSellOrder(), actualOrder.getSellOrder());
    }

    private void checkGridBotView(GridBotDb expectedBotDb, GridBotVw actualBotVw) {
        if (expectedBotDb == null) {
            assertNull(actualBotVw);
            return;
        }

        assertEquals(expectedBotDb.getId(), actualBotVw.getId());
        assertEquals(expectedBotDb.getAsset(), actualBotVw.getAsset());
        assertEquals(expectedBotDb.getOperationAsset(), actualBotVw.getOperationAsset());
        assertEquals(expectedBotDb.getStartPrice(), actualBotVw.getStartPrice());
        assertEquals(expectedBotDb.getEndPrice(), actualBotVw.getEndPrice());
        assertEquals(expectedBotDb.getInvestmentSum(), actualBotVw.getInvestmentSum());
        assertEquals(expectedBotDb.getGridsCount(), actualBotVw.getGridsCount());
        assertEquals(expectedBotDb.getCreationDate(), actualBotVw.getCreationDate().toInstant());
        if (expectedBotDb.getDisablingDate() == null) {
            assertNull(actualBotVw.getDisablingDate());
        } else {
            assertEquals(expectedBotDb.getDisablingDate(), actualBotVw.getDisablingDate().toInstant());
        }
        assertEquals(expectedBotDb.isDisabled, actualBotVw.getIsDisabled());
    }

    private void checkOrderVw(OrderDb expectedOrder, OrderVw actualOrder) {
        if (expectedOrder == null) {
            assertNull(actualOrder);
            return;
        }
        assertEquals(expectedOrder.getId(), actualOrder.getId());
        assertEquals(expectedOrder.getSymbol(), actualOrder.getSymbol());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());
        assertEquals(expectedOrder.getOrigQty(), actualOrder.getOrigQty());
        assertEquals(expectedOrder.getExecutedQty(), actualOrder.getExecutedQty());
        assertEquals(expectedOrder.getStatus(), actualOrder.getStatus());
        assertEquals(expectedOrder.getType(), actualOrder.getType());
        assertEquals(expectedOrder.getSide(), actualOrder.getSide());
        assertEquals(expectedOrder.getTime(), actualOrder.getTime().toInstant());
        assertEquals(expectedOrder.getUpdateTime(), actualOrder.getUpdateTime().toInstant());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());

        checkOrderVw(expectedOrder.getSellOrder(), actualOrder.getSellOrder());
        assertEquals(expectedOrder.getGridBot().getId(), actualOrder.getBotId());
    }

    private void checkOrderDb(Order expectedOrder, OrderDb actualOrder) {
        if (expectedOrder == null) {
            assertNull(actualOrder);
            return;
        }
        assertEquals(expectedOrder.getOrderId(), actualOrder.getId());
        assertEquals(expectedOrder.getSymbol(), actualOrder.getSymbol());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());
        assertEquals(expectedOrder.getOrigQty(), actualOrder.getOrigQty());
        assertEquals(expectedOrder.getExecutedQty(), actualOrder.getExecutedQty());
        assertEquals(expectedOrder.getStatus(), actualOrder.getStatus());
        assertEquals(expectedOrder.getType(), actualOrder.getType());
        assertEquals(expectedOrder.getSide(), actualOrder.getSide());
        assertEquals(expectedOrder.getTime(), actualOrder.getTime());
        assertEquals(expectedOrder.getUpdateTime(), actualOrder.getUpdateTime());
        assertEquals(expectedOrder.getPrice(), actualOrder.getPrice());

        assertNull(actualOrder.getSellOrder());
        assertNull(actualOrder.getGridBot());
    }
}