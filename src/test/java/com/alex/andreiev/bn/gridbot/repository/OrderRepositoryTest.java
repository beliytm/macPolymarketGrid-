package com.alex.andreiev.bn.gridbot.repository;

import com.alex.andreiev.bn.gridbot.DataProvider;
import com.alex.andreiev.bn.gridbot.DbTest;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class OrderRepositoryTest extends DbTest {
    @Test
    void findAllOrders() {
        var expectedList = DataProvider.getOrderDbList();
        expectedList = expectedList.stream().map(orderRepository::save).toList();
        var actualList = orderRepository.findAll();
        assertEquals(expectedList.size(), actualList.size());
        assertEquals(expectedList.get(0).getId(), actualList.get(0).getId());
        assertEquals(expectedList.get(1).getId(), actualList.get(1).getId());
    }

    @Test
    void findActiveOrders() {
        var expectedList = DataProvider.getOrderDbList();
        var activeOrder1 = expectedList.get(0);
        activeOrder1.setStatus(OrderStatus.NEW);
        var filledOrder = expectedList.get(1);
        filledOrder.setStatus(OrderStatus.FILLED);
        var activeOrder2 = expectedList.get(2);
        activeOrder2.setStatus(OrderStatus.PARTIALLY_FILLED);
        var activeOrder1New = orderRepository.save(activeOrder1);
        orderRepository.save(filledOrder);
        var activeOrder2New = orderRepository.save(activeOrder2);
        var actualOrders = orderRepository.findActiveOrders();
        assertEquals(2, actualOrders.size());
        assertTrue(actualOrders.stream().anyMatch(o -> Objects.equals(o.getId(), activeOrder1New.getId())));
        assertTrue(actualOrders.stream().anyMatch(o -> Objects.equals(o.getId(), activeOrder2New.getId())));
    }

    @Test
    void findFilledOrders() {
        var expectedList = DataProvider.getOrderDbList();
        var activeOrder1 = expectedList.get(0);
        activeOrder1.setStatus(OrderStatus.NEW);
        var filledOrder = expectedList.get(1);
        filledOrder.setStatus(OrderStatus.FILLED);
        orderRepository.save(activeOrder1);
        filledOrder = orderRepository.save(filledOrder);

        var filledOrders = orderRepository.findFilledOrders();
        assertEquals(1, filledOrders.size());
        assertEquals(filledOrder.getId(), filledOrders.getFirst().getId());
    }

    @Test
    void findById() {
        var expectedList = DataProvider.getOrderDbList();
        expectedList = expectedList.stream().map(orderRepository::save).toList();
        var expectedOrder = expectedList.get(1);
        var actualOrder = orderRepository.findById(expectedOrder.getId());
        assertEquals(expectedOrder.getId(), actualOrder.getId());
    }

    @Test
    void deleteOrders() {
        var orderList = DataProvider.getOrderDbList();
        orderList = orderList.stream().map(orderRepository::save).toList();
        assertFalse(orderRepository.findAll().isEmpty(), "Db is empty.");
        orderList.forEach(orderRepository::deleteOrder);
        assertTrue(orderRepository.findAll().isEmpty(), "Db is not empty after bot removing");
    }

    @Test
    void checkBotOrderRelation() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        var order = DataProvider.getOrderDbList().getFirst();
        bot = gridBotRepository.save(bot);
        order.setGridBot(bot);
        order = orderRepository.save(order);
        gridBotRepository.refreshGridBot(bot);

        assertEquals(1, bot.getOrders().size());
        assertEquals(order.getId(), bot.getOrders().getFirst().getId());
    }

    @Test
    void checkSellOrderRelation() {
        var list = DataProvider.getOrderDbList();
        var parentOrder = list.get(0);
        parentOrder = orderRepository.save(parentOrder);
        var childOrder = list.get(1);
        childOrder.setSellOrder(parentOrder);
        var newChildOrder = orderRepository.save(childOrder);

        var actualOrder = orderRepository.findAll().stream()
            .filter(order -> order.getId().equals(newChildOrder.getId()))
            .findFirst().orElseThrow();
        assertNotNull(actualOrder.getSellOrder());
        assertEquals(parentOrder.getId(), actualOrder.getSellOrder().getId());
    }

    @Test
    void findUnParentedBuyOrderByBotIdAndPrice() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        bot = gridBotRepository.save(bot);
        var childOrder = DataProvider.getOrderDbList().getFirst();
        childOrder.setSide(OrderSide.BUY);
        childOrder.setGridBot(bot);
        childOrder = orderRepository.save(childOrder);

        var order = orderRepository.findUnParentedBuyOrderByBotIdAndPrice(
            bot.getId(), childOrder.getGridPrice());

        assertEquals(childOrder.getId(), order.getId());
    }

    @Test
    void updateSellOrderForBuyOrder() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        bot = gridBotRepository.save(bot);
        var list = DataProvider.getOrderDbList();
        var parentOrder = list.get(0);
        parentOrder.setGridBot(bot);
        parentOrder.setSide(OrderSide.SELL);
        parentOrder.setGridPrice(300d);

        var childOrder = list.get(1);
        childOrder.setGridBot(bot);
        childOrder.setSide(OrderSide.BUY);
        childOrder.setGridPrice(300d);
        childOrder.setSellOrder(null);

        parentOrder = orderRepository.save(parentOrder);
        childOrder = orderRepository.save(childOrder);

        var affectedRows = orderRepository
            .updateSellOrderForBuyOrder(parentOrder.getGridBot().getId(),
                childOrder.getGridPrice(), parentOrder.getId());

        assertEquals(1, affectedRows, "No rows affected");

        var actualOrder = orderRepository.findById(childOrder.getId());
        assertEquals(parentOrder.getId(), actualOrder.getSellOrder().getId());
    }

    @Test
    void getActiveSellsQty() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        bot = gridBotRepository.save(bot);

        var order = DataProvider.getOrderDbList().getFirst();
        order.setId(1L);
        order.setSide(OrderSide.SELL);
        order.setOrigQty(100d);
        order.setExecutedQty(60d);
        order.setStatus(OrderStatus.PARTIALLY_FILLED);
        order.setGridBot(bot);
        orderRepository.save(order);

        order = DataProvider.getOrderDbList().getFirst();
        order.setId(2L);
        order.setSide(OrderSide.SELL);
        order.setOrigQty(100d);
        order.setStatus(OrderStatus.NEW);
        order.setGridBot(bot);
        orderRepository.save(order);

        order = DataProvider.getOrderDbList().getFirst();
        order.setId(3L);
        order.setSide(OrderSide.SELL);
        order.setOrigQty(100d);
        order.setStatus(OrderStatus.FILLED);
        order.setGridBot(bot);
        orderRepository.save(order);

        order = DataProvider.getOrderDbList().getFirst();
        order.setId(4L);
        order.setSide(OrderSide.BUY);
        order.setOrigQty(200d);
        order.setStatus(OrderStatus.NEW);
        order.setGridBot(bot);
        orderRepository.save(order);

        order = DataProvider.getOrderDbList().getFirst();
        order.setId(5L);
        order.setSide(OrderSide.SELL);
        order.setOrigQty(350d);
        order.setStatus(OrderStatus.FILLED);
        orderRepository.save(order);


        var sum = orderRepository.getActiveSellsQty(bot.getId());
        assertEquals(140, sum);
    }

    @Test
    void cancelOrder() {
        var expectedOrder = DataProvider.getOrderDbList().getFirst();
        expectedOrder.setStatus(OrderStatus.NEW);
        orderRepository.save(expectedOrder);
        orderRepository.cancelOrder(expectedOrder);
        var actualOrder = orderRepository.findById(expectedOrder.getId());
        assertEquals(expectedOrder.getId(), actualOrder.getId());
        assertEquals(actualOrder.getStatus(), OrderStatus.CANCELED);
    }
}