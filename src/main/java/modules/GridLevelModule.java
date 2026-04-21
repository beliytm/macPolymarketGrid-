//src/main/java/com/alex/andreiev/bn/gridbot/modules/GridLevelModule.java
package modules;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Модель уровня сетки для торгового бота
 */
public class GridLevelModule {
    public final BigDecimal price;
    public final BigDecimal orderAmount;

    @JsonCreator
    public GridLevelModule(
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("orderAmount") BigDecimal orderAmount) {
        this.price = price;
        this.orderAmount = orderAmount;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getOrderAmount() {
        return orderAmount;
    }

    @Override
    public String toString() {
        return String.format("GridLevelModule{price=%s, orderAmount=%s}", 
            price != null ? price.toPlainString() : "null",
            orderAmount != null ? orderAmount.toPlainString() : "null");
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        GridLevelModule that = (GridLevelModule) obj;
        return (price != null ? price.equals(that.price) : that.price == null) &&
               (orderAmount != null ? orderAmount.equals(that.orderAmount) : that.orderAmount == null);
    }

    @Override
    public int hashCode() {
        int result = price != null ? price.hashCode() : 0;
        result = 31 * result + (orderAmount != null ? orderAmount.hashCode() : 0);
        return result;
    }
}