package com.alex.andreiev.bn.gridbot.utils;

import java.math.BigDecimal;

import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import modules.SymbolModule.Symbol;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import modules.TradingUtilsModule;
import org.junit.jupiter.api.Test;

public class TradingUtilsTest {

    private static Symbol polySymbol() {
        return PolymarketSymbolFactory.forTickSize("0.01");
    }

    @Test
    void calculateGeometricGridLevels_ValidInput_ReturnsCorrectLevels() {
        // Тестовые данные
        double startPrice = 100.0;
        double endPrice = 200.0;
        int gridCount = 5;
        double investment = 1000.0;
        double ratio = 1.035;
        double baseAmount = 18.38; // добавляем базовую сумму

        var levels = TradingUtilsModule.calculateGeometricGridLevels(startPrice, endPrice, gridCount, false,
            investment, ratio, baseAmount, polySymbol());

        assertNotNull(levels);
        assertEquals(gridCount, levels.size());
        assertEquals(0, BigDecimal.valueOf(startPrice).compareTo(levels.get(0).price));
        assertTrue(levels.get(levels.size() - 1).price.compareTo(BigDecimal.valueOf(endPrice)) <= 0
            || levels.get(levels.size() - 1).price.subtract(BigDecimal.valueOf(endPrice))
                .abs().compareTo(new BigDecimal("0.0000001")) < 0);

        // Проверяем возрастание цен
        for (int i = 1; i < levels.size(); i++) {
            assertTrue(levels.get(i).price.compareTo(levels.get(i-1).price) > 0);
        }
    }

    @Test
    void calculateGeometricGridLevels_SmallInvestment_ThrowsException() {
        assertThrows(RuntimeException.class, () -> {
            TradingUtilsModule.calculateGeometricGridLevels(100, 200, 5, false, 3, 1.035, 18.38, polySymbol());
        });
    }

    @Test
    void calculateGeometricGridLevels_InvalidPriceRange_ThrowsException() {
        assertThrows(RuntimeException.class, () -> {
            TradingUtilsModule.calculateGeometricGridLevels(200, 100, 5, false, 1000, 1.035, 18.38, polySymbol());
        });
    }

    @Test
    void calculateLinearGridLevels_TickAlignedMonotonicAndEndpoints() {
        double start = 0.35;
        double end = 0.65;
        int n = 10;
        var levels = TradingUtilsModule.calculateLinearGridLevels(start, end, n, false, 150.0, 18.38, polySymbol());
        assertEquals(n, levels.size());
        BigDecimal tick = new BigDecimal("0.01");
        assertEquals(0, levels.getFirst().price.compareTo(new BigDecimal("0.35")));
        assertEquals(0, levels.get(n - 1).price.compareTo(new BigDecimal("0.65")));
        for (int i = 1; i < n; i++) {
            assertTrue(levels.get(i).price.compareTo(levels.get(i - 1).price) > 0);
            BigDecimal d = levels.get(i).price.subtract(levels.get(i - 1).price);
            assertEquals(0, d.remainder(tick).stripTrailingZeros().compareTo(BigDecimal.ZERO),
                "step from " + levels.get(i - 1).price + " to " + levels.get(i).price + " not multiple of tick");
        }
    }
}