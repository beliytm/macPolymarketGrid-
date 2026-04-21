//src/main/java/com/alex/andreiev/bn/gridbot/controller/CreateBotController.java
package com.alex.andreiev.bn.gridbot.controller;

import java.math.BigDecimal;
import java.util.Locale;
import modules.GridPreviewServiceModule;
import modules.ParseExceptionModule;
import modules.SearchComboBoxModule;
import modules.BotCreationModule;
import modules.CanvasScrollModule;
import modules.SymbolModule.Symbol;
import modules.ModelDbModule.GridBotDb;
import com.alex.andreiev.bn.gridbot.service.GridBotService;
import modules.NotificationModule;
import modules.CommonUtilsModule;
import modules.ComponentUtilsModule;
import modules.TradingUtilsModule;
import modules.ControllerInitializationModule;

import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import javafx.application.Platform;
import javafx.scene.control.ScrollPane;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import lombok.Getter;

public class CreateBotController {

    /** Пул рынков для поиска и выбора: топ при подключении + результаты Gamma public-search. */
    private final List<PolymarketMarketRow> marketSearchPool;
    private final Function<String, List<PolymarketMarketRow>> gammaOnlineSearch;
    private final GridBotService gridBotService;

    public CreateBotController(List<PolymarketMarketRow> polymarketMarkets, GridBotService gridBotService,
                               Function<String, List<PolymarketMarketRow>> gammaOnlineSearch) {
        this.marketSearchPool = new CopyOnWriteArrayList<>(
            polymarketMarkets != null ? polymarketMarkets : List.of());
        this.gammaOnlineSearch = gammaOnlineSearch != null ? gammaOnlineSearch : q -> List.of();
        this.gridBotService = Objects.requireNonNull(gridBotService, "GridBotService");
    }

    private double oldZoomFactor = 0;
    private boolean isDraggingZoom = false;
    private double lastMouseX = 0;

    @FXML
    private Slider zoomSlider;
    private double zoomFactor = 1.0;

    private Symbol currentSymbol;
    private PolymarketMarketRow currentMarket;
    @Getter
    private GridBotDb createdGridBotDb;

    @FXML
    private ComboBox<String> cbAssetPair;

    @FXML
    private TextField txtFldStartPrice;

    @FXML
    private TextField txtFldEndPrice;

    @FXML
    private TextField txtFldInvestment;

    @FXML
    private CheckBox cbUniformInvestment;

    @FXML
    private TextField txtFldGridCount;

    @FXML
    private TextField txtFldGeometricRatio;

    @FXML
    private ToggleButton tbGridSpacingGeometric;

    @FXML
    private ToggleButton tbGridSpacingLinear;

    @FXML
    private TextField txtFldBaseAmount;

    private ToggleGroup gridSpacingToggleGroup;

    @FXML
    private Label lbRangeAsset;

    @FXML
    private Label lbInvestmentAsset;

    @FXML
    private Label lbOrderPrice;

    @FXML
    private Label lbError;

    @FXML
    private Label lbPolyPriceGuide;

    @FXML
    private Label lbMarketSchedule;

    @FXML
    private Label lbPriceCents;

    @FXML
    private Canvas canvasGrid;

    @FXML
    private HBox hBoxCanvas;

    private ScrollPane canvasScrollPane;

    public void initialize() {
        try {
            ControllerInitializationModule.initializeCreateBotController(
                txtFldGridCount, txtFldStartPrice, txtFldEndPrice, txtFldInvestment,
                txtFldGeometricRatio, txtFldBaseAmount, cbAssetPair, canvasGrid, hBoxCanvas,
                zoomSlider, marketSearchPool, gammaOnlineSearch, this::handleInputTradeChange,
                this::recalculateCanvasHeight,
                (newZoomFactor) -> this.zoomFactor = newZoomFactor
            );

            var firstChild = hBoxCanvas.getChildren().isEmpty() ? null : hBoxCanvas.getChildren().get(0);
            if (!(firstChild instanceof ScrollPane)) {
                throw new IllegalStateException("Ожидался ScrollPane в области превью сетки (hBoxCanvas).");
            }
            canvasScrollPane = (ScrollPane) firstChild;
            loadConfiguration();

            gridSpacingToggleGroup = new ToggleGroup();
            tbGridSpacingGeometric.setToggleGroup(gridSpacingToggleGroup);
            tbGridSpacingLinear.setToggleGroup(gridSpacingToggleGroup);
            tbGridSpacingLinear.setText("%");
            tbGridSpacingGeometric.setSelected(true);
            gridSpacingToggleGroup.selectedToggleProperty().addListener((obs, prev, cur) -> {
                applyGridSpacingToggleStyles();
                updateGeometricRatioFieldState();
                handleInputTradeChange();
                recalculateCanvasHeight();
            });
            applyGridSpacingToggleStyles();
            updateGeometricRatioFieldState();

            if (cbUniformInvestment != null) {
                cbUniformInvestment.setTooltip(new Tooltip(
                    "Одинаковая сумма USDC на каждый уровень: инвестиции ÷ число уровней. "
                        + "Без «пика» по Base amount; поле Base amount всё равно должно быть ≥ 10."));
                cbUniformInvestment.selectedProperty().addListener((o, prev, cur) -> {
                    handleInputTradeChange();
                    recalculateCanvasHeight();
                });
            }

            lbInvestmentAsset.setText("USDC");
            refreshPolymarketPriceHints();

            Platform.runLater(() -> {
                try {
                    recalculateCanvasHeight();
                    handleInputTradeChange();
                } catch (RuntimeException ignored) {
                }
            });

        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during CreateBot controller initialization: " + e.getMessage(), true);
        }
    }

    /** Подсказки по цене 0–1 и допустимому диапазону с учётом шага рынка. */
    private void refreshPolymarketPriceHints() {
        if (lbPolyPriceGuide == null) {
            return;
        }
        if (currentMarket == null || currentSymbol == null) {
            lbPolyPriceGuide.setText(
                "Выберите рынок в списке. На polymarket.com график часто в процентах 1–100% за YES; "
                    + "в боте и в CLOB хранится доля 0–1 (0,42 = 42%). Нижняя граница сетки должна быть меньше верхней.");
            lbRangeAsset.setText("");
            if (lbMarketSchedule != null) {
                lbMarketSchedule.setText("");
            }
            updateCentsSummary();
            return;
        }
        var pf = currentSymbol.getPriceFilter();
        double minP = pf.getMinPrice();
        double maxP = pf.getMaxPrice();
        String tick = formatPrice(pf.getTickSize());
        lbPolyPriceGuide.setText(String.format(Locale.US,
            "На сайте удобно смотреть %% (1–100%%); здесь в полях — доля 0–1 (0.35) или целые проценты 35 и 65. "
                + "Допустимо по бирже: от %s до %s (≈ %.0f%%–%.0f%%), шаг цены %s.",
            formatPrice(minP), formatPrice(maxP), minP * 100.0, maxP * 100.0, tick));
        lbRangeAsset.setText(String.format(Locale.US, "шаг %s", tick));
        if (lbMarketSchedule != null) {
            lbMarketSchedule.setText(currentMarket.scheduleHintRu());
        }
        updateCentsSummary();
    }

    private boolean isLinearGridSpacing() {
        return tbGridSpacingLinear != null && tbGridSpacingLinear.isSelected();
    }

    private boolean isUniformInvestment() {
        return cbUniformInvestment != null && cbUniformInvestment.isSelected();
    }

    private void updateGeometricRatioFieldState() {
        if (txtFldGeometricRatio == null) {
            return;
        }
        boolean linear = isLinearGridSpacing();
        txtFldGeometricRatio.setDisable(linear);
        txtFldGeometricRatio.setOpacity(linear ? 0.45 : 1.0);
    }

    /** Сегмент переключателя: плоский, активный — заливка и обводка одним #1BB394. */
    private void applyGridSpacingToggleStyles() {
        if (tbGridSpacingGeometric == null || tbGridSpacingLinear == null) {
            return;
        }
        final String green = "#1BB394";
        final String borderIdle = "#F3F3F3";
        final String inactive = "#959595";
        final int w = 88;
        final int h = 30;
        String shell = "-fx-font-family: 'Inter'; -fx-font-size: 11px; -fx-font-weight: normal; "
            + "-fx-padding: 4 8 4 8; -fx-background-radius: 0; -fx-border-radius: 0; "
            + "-fx-background-insets: 0; -fx-border-insets: 0; "
            + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent; "
            + "-fx-min-width: " + w + "; -fx-pref-width: " + w + "; -fx-max-width: " + w + "; "
            + "-fx-min-height: " + h + "; -fx-pref-height: " + h + "; -fx-max-height: " + h + "; "
            + "-fx-border-width: 1; ";
        if (tbGridSpacingGeometric.isSelected()) {
            tbGridSpacingGeometric.setStyle(shell
                + "-fx-background-color: " + green + "; -fx-border-color: " + green + "; -fx-text-fill: #FFFFFF;");
            tbGridSpacingLinear.setStyle(shell
                + "-fx-background-color: transparent; -fx-border-color: " + borderIdle + "; -fx-text-fill: "
                + inactive + ";");
        } else {
            tbGridSpacingGeometric.setStyle(shell
                + "-fx-background-color: transparent; -fx-border-color: " + borderIdle + "; -fx-text-fill: "
                + inactive + ";");
            tbGridSpacingLinear.setStyle(shell
                + "-fx-background-color: " + green + "; -fx-border-color: " + green + "; -fx-text-fill: #FFFFFF;");
        }
    }

    private void updateCentsSummary() {
        if (lbPriceCents == null) {
            return;
        }
        try {
            double a = ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice);
            double b = ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice);
            if (a < 0 || b < 0) {
                lbPriceCents.setText("");
                return;
            }
            double lo = Math.min(a, b);
            double hi = Math.max(a, b);
            String gridLine = String.format(Locale.US,
                "Сетка по полям: ≈ %.0f%%–%.0f%% за YES (размах %.0f п.п.)",
                lo * 100.0, hi * 100.0, (hi - lo) * 100.0);
            if (currentSymbol != null) {
                var pf = currentSymbol.getPriceFilter();
                double minP = pf.getMinPrice();
                double maxP = pf.getMaxPrice();
                gridLine += String.format(Locale.US,
                    " На этом рынке CLOB обычно от %.0f%% до %.0f%% (не «0–100» в полях — см. подсказку выше).",
                    minP * 100.0, maxP * 100.0);
            } else {
                gridLine += " Выберите рынок — появится допустимый по бирже диапазон.";
            }
            lbPriceCents.setText(gridLine);
        } catch (RuntimeException e) {
            lbPriceCents.setText("");
        }
    }

    private String formatPrice(double v) {
        int dec = currentSymbol != null ? currentSymbol.getQuoteAssetPrecision() : 4;
        return String.format(Locale.US, "%." + dec + "f", v);
    }

    /**
     * Если в полях введены целые «проценты» 0–100 (35 и 65, 0 и 100 и т.д.), переводит в доли 0–1 для Polymarket.
     * Смешанный ввод вроде 0.35 и 65 намеренно не трогаем.
     */
    private boolean tryNormalizePolymarketIntegerPercentPrices() {
        if (currentMarket == null || currentSymbol == null) {
            return false;
        }
        String ts = txtFldStartPrice.getText() != null ? txtFldStartPrice.getText().trim() : "";
        String te = txtFldEndPrice.getText() != null ? txtFldEndPrice.getText().trim() : "";
        if (ts.isEmpty() || te.isEmpty()) {
            return false;
        }
        double a;
        double b;
        try {
            a = ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice);
            b = ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice);
        } catch (RuntimeException e) {
            return false;
        }
        if (Math.max(a, b) <= 1.0) {
            return false;
        }
        if (Math.min(a, b) < 0 || Math.max(a, b) > 100.0) {
            return false;
        }
        final double eps = 1e-5;
        if (Math.abs(a - Math.rint(a)) > eps || Math.abs(b - Math.rint(b)) > eps) {
            return false;
        }
        double na = a / 100.0;
        double nb = b / 100.0;
        var pf = currentSymbol.getPriceFilter();
        double minP = pf.getMinPrice();
        double maxP = pf.getMaxPrice();
        double lo = Math.min(na, nb);
        double hi = Math.max(na, nb);
        lo = Math.max(minP, Math.min(lo, maxP));
        hi = Math.max(minP, Math.min(hi, maxP));
        if (lo >= hi) {
            double tick = pf.getTickSize();
            lo = minP;
            hi = Math.min(maxP, lo + Math.max(4 * tick, 0.1));
        }
        if (lo >= hi) {
            return false;
        }
        txtFldStartPrice.setText(formatPrice(lo));
        txtFldEndPrice.setText(formatPrice(hi));
        NotificationModule.handleInfo(
            "Цены введены как целые проценты 0–100: сохранены как доли 0–1 для Polymarket (как на сайте).");
        return true;
    }

    private void applyPricePreset(double rawLow, double rawHigh) {
        if (currentSymbol == null) {
            NotificationModule.handleWarning("Сначала выберите рынок.", false);
            return;
        }
        var pf = currentSymbol.getPriceFilter();
        double minP = pf.getMinPrice();
        double maxP = pf.getMaxPrice();
        double lo = Math.max(minP, Math.min(rawLow, rawHigh));
        double hi = Math.max(minP, Math.min(rawHigh, maxP));
        if (lo >= hi) {
            lo = minP;
            hi = maxP;
            if (lo >= hi) {
                return;
            }
        }
        txtFldStartPrice.setText(formatPrice(lo));
        txtFldEndPrice.setText(formatPrice(hi));
        handleInputTradeChange();
    }

    @FXML
    protected void onPresetWide() {
        applyPricePreset(0.05, 0.95);
    }

    @FXML
    protected void onPresetMid() {
        applyPricePreset(0.35, 0.65);
    }

    @FXML
    protected void onPresetNarrow() {
        applyPricePreset(0.48, 0.52);
    }

    /** Запрос «как 0–100% на шкале»: в поля — 0 и 1, затем обрезка под min/max CLOB этого рынка. */
    @FXML
    protected void onPresetFullYes() {
        if (currentSymbol == null) {
            NotificationModule.handleWarning("Сначала выберите рынок.", false);
            return;
        }
        applyPricePreset(0.0, 1.0);
        var pf = currentSymbol.getPriceFilter();
        double minP = pf.getMinPrice();
        double maxP = pf.getMaxPrice();
        if (minP > 0.0005 || maxP < 0.9995) {
            NotificationModule.handleInfo(String.format(
                "Для этого рынка CLOB принимает цены примерно от %s до %s (это и есть максимально широкая сетка).",
                formatPrice(minP), formatPrice(maxP)));
        }
    }

    private void handleInputTradeChange() {
        if (tryNormalizePolymarketIntegerPercentPrices()) {
            handleInputTradeChange();
            return;
        }
        try {
            var investmentSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
            var gridCount = ComponentUtilsModule.getTextFieldIntValue(txtFldGridCount);
            var startPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice);
            var endPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice);
            var geometricRatio = ComponentUtilsModule.getTextFieldDoubleValue(txtFldGeometricRatio);
            var baseAmount = ComponentUtilsModule.getTextFieldDoubleValue(txtFldBaseAmount);

            if (currentSymbol != null) {
                var levels = TradingUtilsModule.calculateGridLevels(isLinearGridSpacing(),
                    isUniformInvestment(),
                    startPrice, endPrice,
                    gridCount, investmentSum, geometricRatio, baseAmount, currentSymbol);
                ComponentUtilsModule.drawBotGridWithLevels(canvasGrid, levels,
                    currentSymbol.getQuoteAssetPrecision(), zoomFactor);

                notifyMainControllerOfGridChange();
            } else {
                ComponentUtilsModule.drawBotGridWithLevels(canvasGrid, Collections.emptyList(), 4, zoomFactor);
            }

            updatePerOrderLabel(investmentSum, gridCount, startPrice, endPrice, geometricRatio);
            TradingUtilsModule.checkGridOrder(startPrice, gridCount, investmentSum, currentSymbol);
            lbError.setText("");
            updateCentsSummary();
        } catch (ParseExceptionModule ignored) {
            updateCentsSummary();
        } catch (RuntimeException ex) {
            lbError.setText(ex.getMessage());
            updateCentsSummary();
        }
    }

    private void notifyMainControllerOfGridChange() {
        try {
            var investmentSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
            var gridCount = ComponentUtilsModule.getTextFieldIntValue(txtFldGridCount);
            var startPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice);
            var endPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice);
            var geometricRatio = ComponentUtilsModule.getTextFieldDoubleValue(txtFldGeometricRatio);
            var baseAmount = ComponentUtilsModule.getTextFieldDoubleValue(txtFldBaseAmount);

            if (currentSymbol != null && startPrice > 0 && endPrice > 0 && gridCount > 0) {
                var levels = TradingUtilsModule.calculateGridLevels(isLinearGridSpacing(),
                    isUniformInvestment(),
                    startPrice, endPrice,
                    gridCount, investmentSum, geometricRatio, baseAmount, currentSymbol);

                GridPreviewServiceModule.updatePreview(levels, currentSymbol.getQuoteAssetPrecision(), zoomFactor);
            }
        } catch (Exception ignored) {
        }
    }

    private void updatePerOrderLabel(Double investmentSum, Integer gridCount, Double startPrice,
                                   Double endPrice, Double geometricRatio) {
        if (investmentSum == null || gridCount == null || investmentSum <= 0 || gridCount < 2
            || currentSymbol == null) {
            lbOrderPrice.setText("");
            return;
        }

        try {
            var levels = TradingUtilsModule.calculateGridLevels(isLinearGridSpacing(),
                isUniformInvestment(),
                startPrice, endPrice,
                gridCount, investmentSum, geometricRatio,
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldBaseAmount), currentSymbol);

            var baseAsset = currentSymbol.getQuoteAsset();
            if (isUniformInvestment()) {
                var per = levels.isEmpty() ? BigDecimal.ZERO : levels.get(0).orderAmount;
                lbOrderPrice.setText(String.format("Равномерно: %s %s на уровень",
                    per.stripTrailingZeros().toPlainString(), baseAsset));
            } else {
                var peakOrderAmount = levels.stream()
                    .map(level -> level.orderAmount)
                    .max(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);
                lbOrderPrice.setText(String.format("Max order: %s %s",
                    peakOrderAmount.stripTrailingZeros().toPlainString(), baseAsset));
            }
        } catch (RuntimeException e) {
            NotificationModule.handleError(e.getMessage(), false);
        }
    }

    private void loadConfiguration() {
        SearchComboBoxModule.loadMarkets(cbAssetPair, marketSearchPool);
    }

    @FXML
    protected void cbAssetPairOnAction() {
        currentMarket = SearchComboBoxModule.handleMarketSelection(cbAssetPair, marketSearchPool);
        if (currentMarket != null) {
            currentSymbol = PolymarketSymbolFactory.forTickSize(currentMarket.getTickSize());
            refreshPolymarketPriceHints();
            boolean startBlank = txtFldStartPrice.getText() == null || txtFldStartPrice.getText().isBlank();
            boolean endBlank = txtFldEndPrice.getText() == null || txtFldEndPrice.getText().isBlank();
            if (startBlank && endBlank) {
                applyPricePreset(0.35, 0.65);
            } else {
                handleInputTradeChange();
            }
        } else {
            currentSymbol = null;
            refreshPolymarketPriceHints();
        }
    }

    @FXML
    protected void cbAssetPairOnKeyPress(KeyEvent event) {
        SearchComboBoxModule.handleKeySearch(cbAssetPair, event);
    }

    @FXML
    protected void onOkClick() {
        try {
            createdGridBotDb = BotCreationModule.createPolymarketBotWithValidation(
                gridBotService, currentMarket,
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice),
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice),
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment),
                ComponentUtilsModule.getTextFieldIntValue(txtFldGridCount),
                isLinearGridSpacing(),
                isUniformInvestment(),
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldGeometricRatio),
                ComponentUtilsModule.getTextFieldDoubleValue(txtFldBaseAmount)
            );

            closeWindow();
        } catch (RuntimeException | InterruptedException e) {
            NotificationModule.handleError(e.getMessage(), true);
        }
    }

    @FXML
    protected void onCloseClick() {
        closeWindow();
    }

    private void closeWindow() {
        var stage = (Stage) txtFldStartPrice.getScene().getWindow();
        SearchComboBoxModule.shutdown();
        stage.close();
    }

    private void recalculateCanvasHeight() {
        var gridCount = ComponentUtilsModule.getTextFieldIntValue(txtFldGridCount);
        var startPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldStartPrice);
        var endPrice = ComponentUtilsModule.getTextFieldDoubleValue(txtFldEndPrice);
        var investmentSum = ComponentUtilsModule.getTextFieldDoubleValue(txtFldInvestment);
        var geometricRatio = ComponentUtilsModule.getTextFieldDoubleValue(txtFldGeometricRatio);
        var baseAmount = ComponentUtilsModule.getTextFieldDoubleValue(txtFldBaseAmount);

        CanvasScrollModule.recalculateCanvasHeight(canvasGrid, canvasScrollPane,
            gridCount, startPrice, endPrice, investmentSum, isLinearGridSpacing(), isUniformInvestment(),
            geometricRatio,
            baseAmount, zoomFactor, currentSymbol);
    }
}
