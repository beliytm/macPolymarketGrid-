//src/main/java/com/alex/andreiev/bn/gridbot/modules/FieldValidationModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import modules.SymbolModule.Symbol;
import modules.TradingUtilsModule;
import modules.ComponentUtilsModule;

/**
 * Модуль для валидации полей форм
 */
public class FieldValidationModule {
    
    /**
     * Валидация полей для изменения бота
     */
    public static void validateChangeBotFields(double investmentSum, Symbol symbol, 
                                             double startPrice, int gridCount) {
        if (investmentSum <= 0) {
            throw new RuntimeException("Investment sum should be greater than 0");
        }
        
        TradingUtilsModule.checkGridOrder(startPrice, gridCount, investmentSum, symbol);
    }
    
    /**
     * Валидация полей для создания бота
     */
    public static void validateCreateBotFields(double startPrice, double endPrice, 
                                             double investmentSum, int gridCount,
                                             double geometricRatio, double baseAmount,
                                             String selectedAssetPair) {
        if (startPrice >= endPrice) {
            throw new RuntimeException("Start price should be less than end price.");
        }

        if (investmentSum <= 0) {
            throw new RuntimeException("Investment sum should be greater than 0");
        }

        if (gridCount < 2) {
            throw new RuntimeException("Grid count should be at least 2");
        }

        if (geometricRatio <= 1.0) {
            throw new RuntimeException("Geometric ratio should be greater than 1.0");
        }

        if (geometricRatio >= 1.6) {
            throw new RuntimeException("Geometric ratio should be less than 1.6");
        }

        if (baseAmount < 1.0) {
            throw new RuntimeException("Base amount should be at least 1 USDT");
        }

        if (selectedAssetPair == null || selectedAssetPair.trim().isEmpty()) {
            throw new RuntimeException("Please select asset pair");
        }
    }
    
    /**
     * Валидация числового поля с минимальным значением
     */
    public static void validateMinValue(double value, double minValue, String fieldName) {
        if (value < minValue) {
            throw new RuntimeException(String.format("%s should be at least %.2f", fieldName, minValue));
        }
    }
    
    /**
     * Валидация числового поля с диапазоном
     */
    public static void validateRange(double value, double minValue, double maxValue, String fieldName) {
        if (value < minValue || value > maxValue) {
            throw new RuntimeException(String.format("%s should be between %.2f and %.2f", 
                fieldName, minValue, maxValue));
        }
    }
    
    /**
     * Валидация строкового поля на пустоту
     */
    public static void validateNotEmpty(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new RuntimeException(String.format("%s cannot be empty", fieldName));
        }
    }
    
    /**
     * Валидация цены с учетом символа
     */
    public static void validatePrice(double price, Symbol symbol, String fieldName) {
        if (price <= 0) {
            throw new RuntimeException(String.format("%s must be greater than 0", fieldName));
        }
        
        if (symbol != null) {
            var adjustedPrice = TradingUtilsModule.adjustOrderPrice(symbol, price);
            if (adjustedPrice == null || adjustedPrice.doubleValue() != price) {
                throw new RuntimeException(String.format("%s does not match symbol precision requirements", fieldName));
            }
        }
    }
    
    /**
     * Валидация количества с учетом символа
     */
    public static void validateQuantity(double quantity, Symbol symbol, String fieldName) {
        if (quantity <= 0) {
            throw new RuntimeException(String.format("%s must be greater than 0", fieldName));
        }
        
        if (symbol != null) {
            var adjustedQuantity = TradingUtilsModule.adjustOrderQuantity(symbol, quantity);
            if (adjustedQuantity == null || adjustedQuantity.doubleValue() <= 0) {
                throw new RuntimeException(String.format("%s does not match symbol quantity requirements", fieldName));
            }
        }
    }
    
    /**
     * Валидация суммы инвестиций с проверкой возможности создания ордеров
     */
    public static void validateInvestmentSum(double investmentSum, double startPrice, 
                                           int gridCount, Symbol symbol) {
        validateMinValue(investmentSum, 0.01, "Investment sum");
        
        if (symbol != null) {
            TradingUtilsModule.checkGridOrder(startPrice, gridCount, investmentSum, symbol);
        }
    }
    
    /**
     * Комплексная валидация настроек геометрической сетки
     */
    public static void validateGeometricGridSettings(double startPrice, double endPrice,
                                                   double investmentSum, int gridCount,
                                                   double geometricRatio, double baseAmount,
                                                   boolean uniformInvestment, Symbol symbol) {
        // Валидация ценового диапазона
        if (startPrice >= endPrice) {
            throw new RuntimeException("Start price must be less than end price");
        }
        
        var priceRange = endPrice - startPrice;
        if (priceRange / startPrice < 0.01) { // Минимум 1% диапазон
            throw new RuntimeException("Price range is too small (minimum 1% difference required)");
        }
        
        // Валидация количества уровней
        if (gridCount < 2) {
            throw new RuntimeException("Grid count must be at least 2");
        }
        
        if (gridCount > 100) {
            throw new RuntimeException("Grid count cannot exceed 100");
        }
        
        // Валидация геометрического коэффициента
        validateRange(geometricRatio, 1.001, 1.6, "Geometric ratio");
        
        double baseMin = (uniformInvestment && symbol != null) ? 1.0 : 10.0;
        validateMinValue(baseAmount, baseMin, "Base amount");
        if (baseAmount > 1_000_000) {
            throw new RuntimeException("Base amount слишком велик — проверьте поле (макс. 1 000 000).");
        }

        if (!uniformInvestment) {
            validateMinValue(investmentSum, baseAmount, "Investment sum");
            var maxLevelAmount = baseAmount * Math.pow(geometricRatio, gridCount - 1);
            if (investmentSum < maxLevelAmount) {
                throw new RuntimeException(String.format(
                    "Investment sum (%.2f) is insufficient for geometric progression. " +
                    "Minimum required: %.2f USDT", investmentSum, maxLevelAmount));
            }
        }
    }

    /** Линейная сетка: равный шаг цены; коэффициент прогрессии не используется. */
    public static void validateLinearGridSettings(double startPrice, double endPrice,
                                                  double investmentSum, int gridCount, double baseAmount,
                                                  boolean uniformInvestment, Symbol symbol) {
        if (startPrice >= endPrice) {
            throw new RuntimeException("Start price must be less than end price");
        }
        var priceRange = endPrice - startPrice;
        if (priceRange / startPrice < 0.01) {
            throw new RuntimeException("Price range is too small (minimum 1% difference required)");
        }
        if (gridCount < 2) {
            throw new RuntimeException("Grid count must be at least 2");
        }
        if (gridCount > 100) {
            throw new RuntimeException("Grid count cannot exceed 100");
        }
        double baseMin = (uniformInvestment && symbol != null) ? 1.0 : 10.0;
        validateMinValue(baseAmount, baseMin, "Base amount");
        if (baseAmount > 1_000_000) {
            throw new RuntimeException("Base amount слишком велик — проверьте поле (макс. 1 000 000).");
        }
        if (!uniformInvestment) {
            validateMinValue(investmentSum, baseAmount, "Investment sum");
        }
        if (symbol != null && symbol.getPriceFilter() != null) {
            double tick = symbol.getPriceFilter().getTickSize();
            if (tick > 0 && priceRange > 0) {
                int maxLevels = (int) Math.floor(priceRange / tick + 1e-9) + 1;
                maxLevels = Math.max(2, maxLevels);
                if (gridCount > maxLevels) {
                    throw new RuntimeException(String.format(
                        "Линейная сетка: от %.4f до %.4f при шаге тика %s помещается не больше %d уровней "
                            + "(каждый уровень — отдельная цена). Сейчас grid count = %d. Уменьшите число уровней "
                            + "или расширьте диапазон цен.",
                        startPrice, endPrice,
                        java.math.BigDecimal.valueOf(tick).stripTrailingZeros().toPlainString(),
                        maxLevels, gridCount));
                }
            }
        }
    }
}