//src/main/java/com/alex/andreiev/bn/gridbot/modules/EventsModule.java
package modules;

import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.ModelDbModule.TradeDb;
import java.util.List;

/**
 * Модуль событий для grid bot приложения
 */
public class EventsModule {

    public static class BotOrdersUpdatedEvent {
        private GridBotDb bot;
        
        public BotOrdersUpdatedEvent(GridBotDb bot) {
            this.bot = bot;
        }
        
        public GridBotDb getBot() {
            return bot;
        }
        
        public void setBot(GridBotDb bot) {
            this.bot = bot;
        }
    }

    public static class OrderEvent {
        private EventType type;
        private OrderDb order;
        
        public OrderEvent(EventType type, OrderDb order) {
            this.type = type;
            this.order = order;
        }
        
        public EventType getType() {
            return type;
        }
        
        public void setType(EventType type) {
            this.type = type;
        }
        
        public OrderDb getOrder() {
            return order;
        }
        
        public void setOrder(OrderDb order) {
            this.order = order;
        }

        public enum EventType {
            ADDED, DELETED, UPDATED
        }
    }

    public static class TradeEvent {
        private long botId;
        private List<TradeDb> trade;
        
        public TradeEvent(long botId, List<TradeDb> trade) {
            this.botId = botId;
            this.trade = trade;
        }
        
        public long getBotId() {
            return botId;
        }
        
        public void setBotId(long botId) {
            this.botId = botId;
        }
        
        public List<TradeDb> getTrade() {
            return trade;
        }
        
        public void setTrade(List<TradeDb> trade) {
            this.trade = trade;
        }
    }
}