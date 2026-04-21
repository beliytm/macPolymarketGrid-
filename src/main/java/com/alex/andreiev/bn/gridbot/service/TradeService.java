package com.alex.andreiev.bn.gridbot.service;

import modules.EventsModule;
import modules.TradeModule.OrderStatus;
import modules.TradeRepositoryModule;
import modules.NotificationModule;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.PublishSubject;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import java.util.List;

@Log4j2
public class TradeService {

    private final OrderService orderService;
    private final TradeRepositoryModule tradeRepository;
    private final Disposable subscriberDescriptor;
    @Getter
    private final PublishSubject<EventsModule.TradeEvent> tradeObservable = PublishSubject.create();

    public TradeService(TradeRepositoryModule tradeRepository, OrderService orderService) {
        this.tradeRepository = tradeRepository;
        this.orderService = orderService;
        this.subscriberDescriptor = subscribeOnOrderEvents();
    }

    private Disposable subscribeOnOrderEvents() {
        return orderService.getOrderObservable()
            .observeOn(Schedulers.io())
            .doOnError(e -> NotificationModule.handleError(e.getMessage(), false))
            .subscribe(this::handleOrderEvent);
    }

    private void handleOrderEvent(EventsModule.OrderEvent orderEvent) {
        try {
            var order = orderEvent.getOrder();
            var botId = order.getGridBot().getId();
            log.info("TradeService: order event {} bot={} orderId={} status={}",
                orderEvent.getType().name(), botId, order.getId(), order.getStatus().name());

            if (!order.getStatus().equals(OrderStatus.PARTIALLY_FILLED) && !order.getStatus().equals(OrderStatus.FILLED)) {
                return;
            }
            // Polymarket fills: on-chain / CLOB trade backfill not implemented in this build.
        } catch (Exception e) {
            NotificationModule.handleError(String.format("TradeService: error handling order id %d: %s",
                orderEvent.getOrder().getId(), e.getMessage()), false);
        }
    }

    public Double getProfitWithNotClosedTrades(long botId) {
        var val = tradeRepository.getProfitWithNotClosedTrades(botId);
        return val != null ? val : 0d;
    }

    public List<modules.ModelDbModule.TradeDb> getSortedTrades(Long botId, int page, int pageSize) {
        if (botId == null) {
            return null;
        }
        return tradeRepository.getTradesSortedByIsBuyerAndTime(botId, page, pageSize);
    }

    public long getTradePairsCount(Long botId) {
        return tradeRepository.getTradePairsCount(botId);
    }

    public void shutdown() {
        this.subscriberDescriptor.dispose();
        this.tradeObservable.onComplete();
    }
}
