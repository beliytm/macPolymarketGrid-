//src/main/java/com/alex/andreiev/bn/gridbot/modules/ModelMapperModule.java
package modules;

import modules.TradeModule.Order;
import modules.TradeModule.Trade;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.ModelDbModule.TotalsDb;
import modules.ModelDbModule.TradeDb;
import modules.ViewModule.GridBotVw;
import modules.ViewModule.OrderVw;
import modules.ViewModule.TotalsVw;
import modules.ViewModule.TradeVw;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Mapper
public interface ModelMapperModule {

    @Mapping(target = "gridBuyPrice", ignore = true)
    @Mapping(target = "sellOrder", ignore = true)
    @Mapping(target = "gridPrice", ignore = true)
    @Mapping(target = "gridBot", ignore = true)
    @Mapping(target = "clobOrderId", ignore = true)
    @Mapping(target = "id", source = "orderId")
    OrderDb convertBnOrderToDBOrder(Order order);

    @Mapping(target = "orders", ignore = true)
    @Mapping(target = "serializedGridLevels", ignore = true)
    @Mapping(target = "linearGrid", ignore = true)
    @Mapping(target = "uniformInvestment", ignore = true)
    GridBotDb convertGridBotViewToGridBotDb(GridBotVw gridBotVw);
    
    GridBotVw convertGridBotDbToGridBotView(GridBotDb gridBotDb);

    @Mapping(target = "gridBuyPrice", ignore = true)
    @Mapping(target = "gridBot", ignore = true)
    OrderDb convertOrderViewToOrderDb(OrderVw orderVw);
    @Mapping(source = "gridBot.id", target = "botId")
    OrderVw convertOrderDbToOrderView(OrderDb orderDb);

    @Mapping(target = "botId", ignore = true)
    @Mapping(target = "convertedCommissionAsset", ignore = true)
    @Mapping(target = "convertedCommission", ignore = true)
    @Mapping(target = "sellOrderId", ignore = true)
    TradeDb convertTradeToTradeDb(Trade trade);

    TradeVw convertTradeDbToTradeView(TradeDb orderDb);

    TotalsVw convertTotalsDbToTotalsView(TotalsDb totalsDb);
    TotalsDb convertTotalsViewToTotalsDb(TotalsVw totalsVw);

    default ObservableList<OrderVw> map(List<OrderDb> list) {
        if ( list == null ) {
            return null;
        }

        ObservableList<OrderVw> observableList = FXCollections.observableArrayList();
        for (OrderDb orderDb : list ) {
            observableList.add( convertOrderDbToOrderView( orderDb ) );
        }

        return observableList;
    }

    default Instant map(ZonedDateTime value) {
        return value != null ? value.toInstant() : null;
    }

    default ZonedDateTime map(Instant value) {
        return value != null ? value.atZone(ZoneId.systemDefault()) : null;
    }
}