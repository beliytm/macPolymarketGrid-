//src/main/java/com/alex/andreiev/bn/gridbot/modules/MathUtilsModule.java
package modules;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public class MathUtilsModule {
    
    public static BigDecimal getDecimal(double value) {
        var b = new BigDecimal(value, MathContext.DECIMAL64);
        return b.setScale(10, RoundingMode.HALF_DOWN).stripTrailingZeros();
    }

    public static BigDecimal getDecimal(String value) {
        return new BigDecimal(value, MathContext.DECIMAL64)
            .setScale(10, RoundingMode.HALF_DOWN)
            .stripTrailingZeros();
    }

    public static boolean isEqual(BigDecimal value1, BigDecimal value2, BigDecimal epsilon) {
        return value1.subtract(value2).abs().compareTo(epsilon) <= 0;
    }

    public static BigDecimal max(BigDecimal value1, BigDecimal value2) {
        return value1.compareTo(value2) >= 0 ? value1 : value2;
    }

    public static BigDecimal min(BigDecimal value1, BigDecimal value2) {
        return value1.compareTo(value2) <= 0 ? value1 : value2;
    }
    
    public static BigDecimal sumOf(BigDecimal... values) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            sum = sum.add(value);
        }
        return sum;
    }
}