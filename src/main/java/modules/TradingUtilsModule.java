//src/main/java/com/alex/andreiev/bn/gridbot/modules/TradingUtilsModule.java
package modules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import modules.BinanceExceptionModule.*;
import modules.BinanceExceptionModule.*;
import modules.BinanceExceptionModule.*;
import modules.BinanceExceptionModule.*;
import modules.GridLevelModule;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderStatus;
import modules.ModelDbModule.GridBotDb;
import modules.ViewModule.OrderVw;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class TradingUtilsModule {
    private static final double GEOMETRIC_RATIO = 1.035;
    /** Для старых ботов без {@link Symbol} (до Polymarket). */
    private static final BigDecimal LEGACY_MIN_ORDER_QUOTE = BigDecimal.ONE;
    private static final int CALCULATION_SCALE = 12;

    /** Минимальная сумма одного ордера в котируемой валюте (USDC на Polymarket — с сайта ~$1). */
    public static BigDecimal minOrderQuotePerGrid(Symbol symbol) {
        if (symbol != null && symbol.getNotionalFilter() != null) {
            return BigDecimal.valueOf(symbol.getNotionalFilter().getMinNotional())
                .setScale(10, RoundingMode.HALF_DOWN)
                .stripTrailingZeros();
        }
        return LEGACY_MIN_ORDER_QUOTE;
    }

    // === ВСТРОЕННЫЕ MATH UTILS ===
    private static BigDecimal getDecimal(double value) {
        var b = new BigDecimal(value, MathContext.DECIMAL64);
        return b.setScale(10, RoundingMode.HALF_DOWN).stripTrailingZeros();
    }

    private static BigDecimal getDecimal(String value) {
        return new BigDecimal(value, MathContext.DECIMAL64)
            .setScale(10, RoundingMode.HALF_DOWN)
            .stripTrailingZeros();
    }

    // === ОСНОВНЫЕ МЕТОДЫ ===

    public static BigDecimal getRoundedByStepSize(double value, double stepSize, int scale) {
        var decimalValue = BigDecimal.valueOf(value)
                .divide(BigDecimal.valueOf(stepSize), scale, RoundingMode.HALF_DOWN);
        return BigDecimal.valueOf(stepSize).multiply(BigDecimal.valueOf(decimalValue.intValue()));
    }

    public static BigDecimal adjustOrderQuantity(Symbol symbol, double quantity) {
        var lotSizeFilter = symbol.getLotSizeFilter();
        if (quantity < lotSizeFilter.getMinQty()) {
            throw new QuantityTooSmallException(quantity, lotSizeFilter.getMinQty());
        }

        if (quantity > lotSizeFilter.getMaxQty())
            throw new QuantityTooBigException(quantity, lotSizeFilter.getMaxQty());

        return getRoundedByStepSize(quantity, lotSizeFilter.getStepSize(), 
            symbol.getBaseAssetPrecision());
    }

    public static BigDecimal[] calculateGridAmounts(Double investmentSum, Integer gridsCount, Double gridMultiplier) {
        BigDecimal[] gridAmounts = new BigDecimal[gridsCount];
        BigDecimal totalInvestment = BigDecimal.valueOf(investmentSum);
        BigDecimal multiplier = BigDecimal.valueOf(gridMultiplier);
    
        for (int i = 0; i < gridsCount; i++) {
            gridAmounts[i] = totalInvestment
                .divide(BigDecimal.valueOf(gridsCount), 2, RoundingMode.HALF_UP)
                .multiply(multiplier);
        }
        return gridAmounts;
    }

    public static BigDecimal adjustOrderPrice(Symbol symbol, double price) {
        var priceFilter = symbol.getPriceFilter();
        if (price < priceFilter.getMinPrice()) {
            throw new PriceTooSmallException(price, priceFilter.getMinPrice());
        }

        if (price > priceFilter.getMaxPrice()) {
            throw new PriceTooBigException(price, priceFilter.getMaxPrice());
        }

        return getRoundedByStepSize(price, priceFilter.getTickSize(),
            symbol.getQuoteAssetPrecision());
    }

    /** Распределение сумм по уровням (как в геометрической сетке), общая сумма ≈ {@code totalInvestment}. */
    private static List<BigDecimal> buildDistributedOrderAmounts(int gridCount, double baseAmount,
                                                                 BigDecimal minOrder, double totalInvestment) {
        int peakPosition = Math.max(1, Math.min((int) Math.round(gridCount * 0.3), gridCount));
        BigDecimal baseOrderAmount = new BigDecimal(String.valueOf(baseAmount));
        BigDecimal step = new BigDecimal("10");
        List<BigDecimal> amounts = new ArrayList<>(gridCount);

        for (int i = 0; i < peakPosition; i++) {
            BigDecimal amount = baseOrderAmount.add(step.multiply(getDecimal(i)));
            amounts.add(amount);
        }

        BigDecimal peakAmount = amounts.get(peakPosition - 1);
        BigDecimal remainingGrids = getDecimal(gridCount - peakPosition);
        BigDecimal decreaseStep = (peakAmount.subtract(baseOrderAmount))
            .divide(remainingGrids, CALCULATION_SCALE, RoundingMode.HALF_DOWN);

        for (int i = peakPosition; i < gridCount; i++) {
            BigDecimal amount = peakAmount.subtract(
                decreaseStep.multiply(getDecimal(i - peakPosition + 1)));
            amounts.add(amount);
        }

        if (amounts.stream().anyMatch(amount -> amount.compareTo(minOrder) < 0)) {
            throw new RuntimeException(String.format(
                "После распределения некоторые ордера меньше минимума в %s USDC. Увеличьте общую сумму инвестиций.",
                minOrder.toPlainString()
            ));
        }

        BigDecimal currentSum = amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        if (getDecimal(totalInvestment).compareTo(minOrder) < 0) {
            throw new RuntimeException(String.format(
                "Недостаточная сумма инвестиций. Минимум: %s USDC на бота. Указано: %s USDC",
                minOrder.toPlainString(), getDecimal(totalInvestment).toPlainString()));
        }

        BigDecimal adjustmentFactor = getDecimal(totalInvestment)
            .divide(currentSum, CALCULATION_SCALE, RoundingMode.HALF_DOWN);

        return amounts.stream()
            .map(amount -> {
                BigDecimal adjustedAmount = amount.multiply(adjustmentFactor);
                return adjustedAmount.compareTo(minOrder) < 0 ? minOrder : adjustedAmount;
            })
            .collect(Collectors.toList());
    }

    /**
     * Равные суммы на уровень: {@code totalInvestment} / {@code gridCount}.
     * Уровень может быть меньше минимального ордера биржи — тогда воркер не выставит ордер, пока не накопится бюджет
     * по открытым BUY (см. {@code GridBotWorker}); достаточно {@code totalInvestment ≥ minOrder} на весь бот.
     */
    private static List<BigDecimal> buildUniformOrderAmounts(int gridCount, BigDecimal minOrder,
                                                             double totalInvestment) {
        BigDecimal total = getDecimal(totalInvestment);
        if (total.compareTo(minOrder) < 0) {
            throw new RuntimeException(String.format(
                "Равномерное распределение: общая сумма %s USDC меньше минимума %s USDC для одного ордера.",
                total.toPlainString(), minOrder.toPlainString()));
        }
        BigDecimal per = total.divide(getDecimal(gridCount), CALCULATION_SCALE, RoundingMode.HALF_DOWN);
        List<BigDecimal> amounts = new ArrayList<>(gridCount);
        for (int i = 0; i < gridCount; i++) {
            amounts.add(per);
        }
        BigDecimal sum = amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainder = total.subtract(sum);
        if (remainder.compareTo(BigDecimal.ZERO) != 0 && !amounts.isEmpty()) {
            int last = gridCount - 1;
            BigDecimal adjusted = amounts.get(last).add(remainder);
            amounts.set(last, adjusted);
        }
        return amounts;
    }

    private static List<BigDecimal> buildOrderAmounts(boolean uniformInvestment, int gridCount, double baseAmount,
                                                      BigDecimal minOrder, double totalInvestment) {
        if (uniformInvestment) {
            return buildUniformOrderAmounts(gridCount, minOrder, totalInvestment);
        }
        return buildDistributedOrderAmounts(gridCount, baseAmount, minOrder, totalInvestment);
    }

    public static List<GridLevelModule> calculateGridLevels(boolean linearSpacing, boolean uniformInvestment,
                                                            double startPrice, double endPrice,
                                                            int gridCount, double totalInvestment,
                                                            double geometricRatio, double baseAmount,
                                                            Symbol symbol) {
        if (linearSpacing) {
            return calculateLinearGridLevels(startPrice, endPrice, gridCount, uniformInvestment,
                totalInvestment, baseAmount, symbol);
        }
        return calculateGeometricGridLevels(startPrice, endPrice, gridCount, uniformInvestment,
            totalInvestment, geometricRatio, baseAmount, symbol);
    }

    /**
     * Линейная сетка: равномерное деление диапазона, затем привязка к шагу тика биржи (на Polymarket
     * обычно 0.01 → целые проценты 35%, 36%, … без «40.9%»).
     */
    public static List<GridLevelModule> calculateLinearGridLevels(double startPrice, double endPrice,
                                                                  int gridCount, boolean uniformInvestment,
                                                                  double totalInvestment,
                                                                  double baseAmount, Symbol symbol) {
        if (!(endPrice > startPrice)) {
            throw new RuntimeException("End price must be greater than start price.");
        }
        if (gridCount < 2) {
            throw new RuntimeException("Grid count must be at least 2");
        }
        BigDecimal minOrder = minOrderQuotePerGrid(symbol);
        BigDecimal lo = adjustOrderPrice(symbol, startPrice);
        BigDecimal hi = adjustOrderPrice(symbol, endPrice);
        if (lo.compareTo(hi) >= 0) {
            throw new RuntimeException("End price must be greater than start price after tick rounding.");
        }
        double tick = symbol.getPriceFilter().getTickSize();
        int scale = symbol.getQuoteAssetPrecision();
        BigDecimal tickBd = BigDecimal.valueOf(tick).setScale(Math.max(scale, 8), RoundingMode.HALF_DOWN);

        List<BigDecimal> prices = new ArrayList<>(gridCount);
        BigDecimal span = hi.subtract(lo);
        for (int i = 0; i < gridCount; i++) {
            double t = (double) i / (double) (gridCount - 1);
            BigDecimal raw = lo.add(span.multiply(BigDecimal.valueOf(t)));
            BigDecimal snapped = adjustOrderPrice(symbol, raw.doubleValue());
            prices.add(snapped);
        }
        prices.set(0, lo);
        prices.set(gridCount - 1, hi);

        for (int i = 1; i < gridCount - 1; i++) {
            if (prices.get(i).compareTo(prices.get(i - 1)) <= 0) {
                BigDecimal bumped = prices.get(i - 1).add(tickBd);
                if (bumped.compareTo(hi) >= 0) {
                    throw new RuntimeException(String.format(
                        "Линейный режим (%%): между ценами слишком мало шагов тика (шаг %s). "
                            + "Уменьшите число уровней сетки или расширьте диапазон цен.",
                        BigDecimal.valueOf(tick).stripTrailingZeros().toPlainString()));
                }
                prices.set(i, bumped);
            }
        }
        if (prices.get(gridCount - 2).compareTo(hi) >= 0) {
            throw new RuntimeException(String.format(
                "Линейный режим (%%): предпоследний уровень не помещается до верхней границы при шаге %s. "
                    + "Уменьшите «Grid count».",
                BigDecimal.valueOf(tick).stripTrailingZeros().toPlainString()));
        }

        List<BigDecimal> amounts = buildOrderAmounts(uniformInvestment, gridCount, baseAmount, minOrder,
            totalInvestment);
        List<GridLevelModule> levels = new ArrayList<>(gridCount);
        for (int i = 0; i < gridCount; i++) {
            levels.add(new GridLevelModule(prices.get(i), amounts.get(i)));
        }
        return levels;
    }

    public static List<GridLevelModule> calculateGeometricGridLevels(double startPrice, double endPrice,
                                                     int gridCount, boolean uniformInvestment,
                                                     double totalInvestment,
                                                     double geometricRatio, double baseAmount,
                                                     Symbol symbol) {
        if (!(endPrice > startPrice)) {
            throw new RuntimeException("End price must be greater than start price.");
        }
        BigDecimal minOrder = minOrderQuotePerGrid(symbol);
        List<GridLevelModule> levels = new ArrayList<>(gridCount);
        
        double r = geometricRatio;
        double S = endPrice - startPrice;
        double d = (S * (1 - r)) / (1 - Math.pow(r, gridCount));
        
        List<BigDecimal> prices = new ArrayList<>(gridCount);
        prices.add(getDecimal(startPrice));
        
        BigDecimal currentPrice = getDecimal(startPrice);
        for (int i = 1; i < gridCount; i++) {
            BigDecimal step = getDecimal(d * Math.pow(r, i-1));
            currentPrice = currentPrice.add(step);
            prices.add(currentPrice);
        }

        BigDecimal actualRange = prices.get(prices.size() - 1).subtract(prices.get(0));
        BigDecimal targetRange = getDecimal(endPrice - startPrice);
        BigDecimal scaleFactor = targetRange.divide(actualRange, CALCULATION_SCALE, RoundingMode.HALF_DOWN);
        
        prices = prices.stream()
            .map(price -> price.subtract(getDecimal(startPrice))
                .multiply(scaleFactor)
                .add(getDecimal(startPrice))
                .setScale(CALCULATION_SCALE, RoundingMode.HALF_DOWN))
            .collect(Collectors.toList());

        List<BigDecimal> amounts = buildOrderAmounts(uniformInvestment, gridCount, baseAmount, minOrder,
            totalInvestment);

        for (int i = 0; i < gridCount; i++) {
            levels.add(new GridLevelModule(prices.get(i), amounts.get(i)));
        }

        return levels;
    }

    public static void checkGridOrder(Double startPrice, Integer gridCount, Double investmentSum, 
                                    Symbol symbol) {
        if (investmentSum == null || gridCount == null || startPrice == null || symbol == null) {
            return;
        }

        var minPrice = symbol.getPriceFilter().getMinPrice();
        if (startPrice < minPrice) {
            throw new RuntimeException(String.format("Minimal asset price (%s) " +
                "is less than allowed (%s)", getDecimal(startPrice), getDecimal(minPrice))
            );
        }

        BigDecimal minOrder = minOrderQuotePerGrid(symbol);
        if (getDecimal(investmentSum).compareTo(minOrder) < 0) {
            throw new RuntimeException(String.format(
                "Сумма инвестиций %s %s меньше минимума %s %s (один ордер минимум; остальные уровни — по мере "
                    + "баланса и открытых BUY).",
                getDecimal(investmentSum), symbol.getQuoteAsset(),
                minOrder.toPlainString(), symbol.getQuoteAsset()));
        }
    }

    public static BigDecimal getBotGridInterval(GridBotDb bot, int scale) {
        return getDecimal(bot.getEndPrice() - bot.getStartPrice())
            .divide(getDecimal(bot.getGridsCount()), scale, RoundingMode.HALF_DOWN);
    }

    public static ObservableList<OrderVw> getActiveOrdersVw(List<OrderVw> orders) {
        var activeOrders = orders.stream()
            .filter(o -> o.getStatus().equals(OrderStatus.NEW) ||
                o.getStatus().equals(OrderStatus.PARTIALLY_FILLED))
            .toList();
        return FXCollections.observableArrayList(activeOrders);
    }
}