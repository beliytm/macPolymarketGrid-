package modules;

/*
@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-04-21T18:50:57+0200",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.9 (Homebrew)"
)
*/
public class ModelMapperModuleImpl implements ModelMapperModule {

    @Override
    public ModelDbModule.OrderDb convertBnOrderToDBOrder(TradeModule.Order order) {
        if ( order == null ) {
            return null;
        }

        ModelDbModule.OrderDb.OrderDbBuilder orderDb = ModelDbModule.OrderDb.builder();

        orderDb.id( order.getOrderId() );
        orderDb.symbol( order.getSymbol() );
        orderDb.price( order.getPrice() );
        orderDb.origQty( order.getOrigQty() );
        orderDb.executedQty( order.getExecutedQty() );
        orderDb.status( order.getStatus() );
        orderDb.type( order.getType() );
        orderDb.side( order.getSide() );
        orderDb.time( order.getTime() );
        orderDb.updateTime( order.getUpdateTime() );

        return orderDb.build();
    }

    @Override
    public ModelDbModule.GridBotDb convertGridBotViewToGridBotDb(ViewModule.GridBotVw gridBotVw) {
        if ( gridBotVw == null ) {
            return null;
        }

        ModelDbModule.GridBotDb.GridBotDbBuilder gridBotDb = ModelDbModule.GridBotDb.builder();

        gridBotDb.id( gridBotVw.getId() );
        gridBotDb.asset( gridBotVw.getAsset() );
        gridBotDb.operationAsset( gridBotVw.getOperationAsset() );
        gridBotDb.startPrice( gridBotVw.getStartPrice() );
        gridBotDb.endPrice( gridBotVw.getEndPrice() );
        gridBotDb.investmentSum( gridBotVw.getInvestmentSum() );
        gridBotDb.gridsCount( gridBotVw.getGridsCount() );
        gridBotDb.creationDate( map( gridBotVw.getCreationDate() ) );
        gridBotDb.disablingDate( map( gridBotVw.getDisablingDate() ) );
        gridBotDb.isDisabled( gridBotVw.getIsDisabled() );
        gridBotDb.totals( convertTotalsViewToTotalsDb( gridBotVw.getTotals() ) );

        return gridBotDb.build();
    }

    @Override
    public ViewModule.GridBotVw convertGridBotDbToGridBotView(ModelDbModule.GridBotDb gridBotDb) {
        if ( gridBotDb == null ) {
            return null;
        }

        ViewModule.GridBotVw.GridBotVwBuilder gridBotVw = ViewModule.GridBotVw.builder();

        gridBotVw.id( gridBotDb.getId() );
        gridBotVw.asset( gridBotDb.getAsset() );
        gridBotVw.operationAsset( gridBotDb.getOperationAsset() );
        gridBotVw.startPrice( gridBotDb.getStartPrice() );
        gridBotVw.endPrice( gridBotDb.getEndPrice() );
        gridBotVw.investmentSum( gridBotDb.getInvestmentSum() );
        gridBotVw.gridsCount( gridBotDb.getGridsCount() );
        gridBotVw.creationDate( map( gridBotDb.getCreationDate() ) );
        gridBotVw.disablingDate( map( gridBotDb.getDisablingDate() ) );
        gridBotVw.isDisabled( gridBotDb.getIsDisabled() );
        gridBotVw.totals( convertTotalsDbToTotalsView( gridBotDb.getTotals() ) );

        return gridBotVw.build();
    }

    @Override
    public ModelDbModule.OrderDb convertOrderViewToOrderDb(ViewModule.OrderVw orderVw) {
        if ( orderVw == null ) {
            return null;
        }

        ModelDbModule.OrderDb.OrderDbBuilder orderDb = ModelDbModule.OrderDb.builder();

        orderDb.id( orderVw.getId() );
        orderDb.symbol( orderVw.getSymbol() );
        orderDb.price( orderVw.getPrice() );
        orderDb.origQty( orderVw.getOrigQty() );
        orderDb.executedQty( orderVw.getExecutedQty() );
        orderDb.status( orderVw.getStatus() );
        orderDb.type( orderVw.getType() );
        orderDb.side( orderVw.getSide() );
        orderDb.time( map( orderVw.getTime() ) );
        orderDb.updateTime( map( orderVw.getUpdateTime() ) );
        orderDb.gridPrice( orderVw.getGridPrice() );
        orderDb.linkedBuyOrderId( orderVw.getLinkedBuyOrderId() );
        orderDb.sellOrder( convertOrderViewToOrderDb( orderVw.getSellOrder() ) );

        return orderDb.build();
    }

    @Override
    public ViewModule.OrderVw convertOrderDbToOrderView(ModelDbModule.OrderDb orderDb) {
        if ( orderDb == null ) {
            return null;
        }

        ViewModule.OrderVw.OrderVwBuilder orderVw = ViewModule.OrderVw.builder();

        orderVw.botId( orderDbGridBotId( orderDb ) );
        orderVw.id( orderDb.getId() );
        orderVw.symbol( orderDb.getSymbol() );
        orderVw.price( orderDb.getPrice() );
        orderVw.origQty( orderDb.getOrigQty() );
        orderVw.executedQty( orderDb.getExecutedQty() );
        orderVw.status( orderDb.getStatus() );
        orderVw.type( orderDb.getType() );
        orderVw.side( orderDb.getSide() );
        orderVw.time( map( orderDb.getTime() ) );
        orderVw.updateTime( map( orderDb.getUpdateTime() ) );
        orderVw.gridPrice( orderDb.getGridPrice() );
        orderVw.sellOrder( convertOrderDbToOrderView( orderDb.getSellOrder() ) );
        orderVw.linkedBuyOrderId( orderDb.getLinkedBuyOrderId() );

        return orderVw.build();
    }

    @Override
    public ModelDbModule.TradeDb convertTradeToTradeDb(TradeModule.Trade trade) {
        if ( trade == null ) {
            return null;
        }

        ModelDbModule.TradeDb.TradeDbBuilder tradeDb = ModelDbModule.TradeDb.builder();

        tradeDb.id( trade.getId() );
        tradeDb.symbol( trade.getSymbol() );
        tradeDb.orderId( trade.getOrderId() );
        tradeDb.price( trade.getPrice() );
        tradeDb.qty( trade.getQty() );
        tradeDb.quoteQty( trade.getQuoteQty() );
        tradeDb.commission( trade.getCommission() );
        tradeDb.commissionAsset( trade.getCommissionAsset() );
        tradeDb.time( trade.getTime() );
        tradeDb.isBuyer( trade.getIsBuyer() );
        tradeDb.isMaker( trade.getIsMaker() );
        tradeDb.isBestMatch( trade.getIsBestMatch() );

        return tradeDb.build();
    }

    @Override
    public ViewModule.TradeVw convertTradeDbToTradeView(ModelDbModule.TradeDb orderDb) {
        if ( orderDb == null ) {
            return null;
        }

        ViewModule.TradeVw.TradeVwBuilder tradeVw = ViewModule.TradeVw.builder();

        tradeVw.symbol( orderDb.getSymbol() );
        tradeVw.id( orderDb.getId() );
        tradeVw.orderId( orderDb.getOrderId() );
        tradeVw.botId( orderDb.getBotId() );
        tradeVw.price( orderDb.getPrice() );
        tradeVw.qty( orderDb.getQty() );
        tradeVw.quoteQty( orderDb.getQuoteQty() );
        tradeVw.commission( orderDb.getCommission() );
        tradeVw.commissionAsset( orderDb.getCommissionAsset() );
        tradeVw.convertedCommission( orderDb.getConvertedCommission() );
        tradeVw.convertedCommissionAsset( orderDb.getConvertedCommissionAsset() );
        tradeVw.time( map( orderDb.getTime() ) );
        tradeVw.isBuyer( orderDb.getIsBuyer() );
        tradeVw.isMaker( orderDb.getIsMaker() );
        tradeVw.isBestMatch( orderDb.getIsBestMatch() );
        tradeVw.sellOrderId( orderDb.getSellOrderId() );

        return tradeVw.build();
    }

    @Override
    public ViewModule.TotalsVw convertTotalsDbToTotalsView(ModelDbModule.TotalsDb totalsDb) {
        if ( totalsDb == null ) {
            return null;
        }

        ViewModule.TotalsVw.TotalsVwBuilder totalsVw = ViewModule.TotalsVw.builder();

        if ( totalsDb.getId() != null ) {
            totalsVw.id( totalsDb.getId() );
        }
        totalsVw.bot( totalsDb.getBot() );
        if ( totalsDb.getTotalProfit() != null ) {
            totalsVw.totalProfit( totalsDb.getTotalProfit() );
        }
        if ( totalsDb.getGridProfit() != null ) {
            totalsVw.gridProfit( totalsDb.getGridProfit() );
        }
        if ( totalsDb.getFloatingProfit() != null ) {
            totalsVw.floatingProfit( totalsDb.getFloatingProfit() );
        }

        return totalsVw.build();
    }

    @Override
    public ModelDbModule.TotalsDb convertTotalsViewToTotalsDb(ViewModule.TotalsVw totalsVw) {
        if ( totalsVw == null ) {
            return null;
        }

        ModelDbModule.TotalsDb.TotalsDbBuilder totalsDb = ModelDbModule.TotalsDb.builder();

        totalsDb.id( totalsVw.getId() );
        totalsDb.bot( totalsVw.getBot() );
        totalsDb.totalProfit( totalsVw.getTotalProfit() );
        totalsDb.gridProfit( totalsVw.getGridProfit() );
        totalsDb.floatingProfit( totalsVw.getFloatingProfit() );

        return totalsDb.build();
    }

    private Long orderDbGridBotId(ModelDbModule.OrderDb orderDb) {
        if ( orderDb == null ) {
            return null;
        }
        ModelDbModule.GridBotDb gridBot = orderDb.getGridBot();
        if ( gridBot == null ) {
            return null;
        }
        Long id = gridBot.getId();
        if ( id == null ) {
            return null;
        }
        return id;
    }
}
