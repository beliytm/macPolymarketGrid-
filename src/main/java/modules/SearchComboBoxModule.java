//src/main/java/com/alex/andreiev/bn/gridbot/modules/SearchComboBoxModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.polymarket.CyrillicLatinSearchUtil;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyEvent;

/**
 * Модуль для управления поиском в ComboBox
 * Автономный модуль для фильтрации и поиска элементов
 */
public class SearchComboBoxModule {

    private static final long DELAY_BETWEEN_KEYS = 450;
    private static final String P_BINDING = "polymarket.marketSearchBinding";
    private static final String P_SEARCH_FUTURE = "polymarket.searchFuture";
    private static final String P_SEARCH_GEN = "polymarket.searchGen";

    private static ScheduledExecutorService executor;
    private static StringBuilder typedText = new StringBuilder();

    private static synchronized ScheduledExecutorService executor() {
        if (executor == null || executor.isShutdown()) {
            executor = Executors.newScheduledThreadPool(1);
        }
        return executor;
    }

    private record MarketSearchBinding(List<PolymarketMarketRow> pool,
                                       Function<String, List<PolymarketMarketRow>> online) {
    }

    /**
     * Настройка поискового ComboBox для рынков Polymarket: локальный пул + опционально Gamma public-search.
     */
    public static void setupSearchableMarketComboBox(ComboBox<String> comboBox,
                                                     List<PolymarketMarketRow> marketPool,
                                                     Function<String, List<PolymarketMarketRow>> onlineSearch) {
        comboBox.getProperties().put(P_BINDING, new MarketSearchBinding(
            Objects.requireNonNull(marketPool, "marketPool"),
            onlineSearch != null ? onlineSearch : q -> List.of()));

        comboBox.setEditable(true);
        comboBox.getEditor().setPromptText("Type to search tokens...");

        comboBox.setOnMouseClicked(event -> {
            if (!comboBox.isShowing()) {
                comboBox.show();
            }
            event.consume();
        });

        comboBox.getEditor().textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                requestDebouncedSearch(comboBox);
            }
        });
    }

    /**
     * Обработка поиска по клавишам (навигация и т.п., когда нужно обновить список по текущему редактору).
     */
    public static void handleKeySearch(ComboBox<String> comboBox, KeyEvent event) {
        requestDebouncedSearch(comboBox);
    }

    private static AtomicLong searchGen(ComboBox<?> combo) {
        return (AtomicLong) combo.getProperties().computeIfAbsent(P_SEARCH_GEN, k -> new AtomicLong(0));
    }

    private static void cancelSearchFuture(ComboBox<String> combo) {
        Object o = combo.getProperties().get(P_SEARCH_FUTURE);
        if (o instanceof ScheduledFuture<?> f && !f.isCancelled()) {
            f.cancel(false);
        }
    }

    private static void mergeRemoteIntoPool(List<PolymarketMarketRow> pool, List<PolymarketMarketRow> remote) {
        if (remote == null || remote.isEmpty()) {
            return;
        }
        for (PolymarketMarketRow m : remote) {
            if (m.getSlug() == null || m.getSlug().isBlank()) {
                continue;
            }
            if (pool.stream().noneMatch(p -> m.getSlug().equals(p.getSlug()))) {
                pool.add(m);
            }
        }
    }

    /**
     * Локальные совпадения по пулу, затем хиты удалённого поиска (порядок Gamma), без дубликатов slug.
     */
    private static void rebuildMarketComboItems(ComboBox<String> combo, List<PolymarketMarketRow> pool,
                                                String editorRaw, List<PolymarketMarketRow> remoteHits) {
        if (remoteHits != null && !remoteHits.isEmpty()) {
            mergeRemoteIntoPool(pool, remoteHits);
        }
        String q = PolymarketMarketRow.normalizeForSearch(editorRaw);
        List<String> labels = new ArrayList<>();
        LinkedHashSet<String> seenSlugs = new LinkedHashSet<>();
        for (PolymarketMarketRow m : pool) {
            if (m.matchesSearch(q)) {
                labels.add(m.displayLabel());
                if (m.getSlug() != null) {
                    seenSlugs.add(m.getSlug());
                }
            }
        }
        if (remoteHits != null) {
            for (PolymarketMarketRow m : remoteHits) {
                if (m.getSlug() != null && !seenSlugs.contains(m.getSlug())) {
                    labels.add(m.displayLabel());
                    seenSlugs.add(m.getSlug());
                }
            }
        }
        combo.getItems().setAll(labels);
        if (!combo.isShowing()) {
            combo.show();
        }
    }

    private static void requestDebouncedSearch(ComboBox<String> combo) {
        Object bind = combo.getProperties().get(P_BINDING);
        if (!(bind instanceof MarketSearchBinding b)) {
            return;
        }
        List<PolymarketMarketRow> pool = b.pool();
        Function<String, List<PolymarketMarketRow>> online = b.online();
        String editorText = combo.getEditor().getText();

        cancelSearchFuture(combo);
        long myGen = searchGen(combo).incrementAndGet();
        rebuildMarketComboItems(combo, pool, editorText, null);

        String trimmed = editorText == null ? "" : editorText.trim();
        if (!CyrillicLatinSearchUtil.gammaRemoteSearchEligible(trimmed)) {
            return;
        }

        ScheduledFuture<?> fut = executor().schedule(() -> {
            if (myGen != searchGen(combo).get()) {
                return;
            }
            CompletableFuture.supplyAsync(() -> {
                try {
                    return online.apply(trimmed);
                } catch (Exception e) {
                    return List.<PolymarketMarketRow>of();
                }
            }).thenAccept(remote -> Platform.runLater(() -> {
                if (myGen != searchGen(combo).get()) {
                    return;
                }
                rebuildMarketComboItems(combo, pool, combo.getEditor().getText(), remote);
            }));
        }, DELAY_BETWEEN_KEYS, TimeUnit.MILLISECONDS);
        combo.getProperties().put(P_SEARCH_FUTURE, fut);
    }

    /** Возвращает выбранный рынок по подписи в ComboBox или по тексту редактора (вставка с сайта). */
    public static PolymarketMarketRow handleMarketSelection(ComboBox<String> comboBox,
                                                            List<PolymarketMarketRow> markets) {
        String selectedValue = comboBox.getValue();
        if (selectedValue == null || selectedValue.isBlank()) {
            return null;
        }
        var exact = markets.stream()
            .filter(m -> m.displayLabel().equals(selectedValue))
            .findFirst();
        if (exact.isPresent()) {
            return exact.get();
        }
        var loose = markets.stream()
            .filter(m -> m.matchesSearch(selectedValue))
            .toList();
        if (loose.size() == 1) {
            return loose.get(0);
        }
        if (loose.size() > 1) {
            String slugGuess = PolymarketMarketRow.normalizeForSearch(selectedValue)
                .replaceAll("[^a-z0-9\\-]+", "");
            return loose.stream()
                .filter(m -> m.getSlug() != null
                    && PolymarketMarketRow.normalizeForSearch(m.getSlug()).equals(slugGuess))
                .findFirst()
                .or(() -> loose.stream()
                    .filter(m -> m.getQuestion() != null
                        && m.getQuestion().trim().equalsIgnoreCase(selectedValue.trim()))
                    .findFirst())
                .orElse(loose.get(0));
        }
        return null;
    }

    /**
     * Обработка последовательного ввода для автовыбора
     */
    public static void processSequence(ComboBox<String> comboBox) {
        var sequence = typedText.toString().toLowerCase();
        for (String item : comboBox.getItems()) {
            if (item.toLowerCase().startsWith(sequence)) {
                Platform.runLater(() -> {
                    var index = comboBox.getItems().indexOf(item);
                    comboBox.getSelectionModel().clearAndSelect(index);
                    var s = ((ComboBoxListViewSkin<?>) comboBox.getSkin());
                    var lv = (ListView<?>) s.getPopupContent();
                    lv.scrollTo(index);
                    comboBox.show();
                });
                break;
            }
        }
        typedText.setLength(0);
    }

    /**
     * Загрузка всех доступных символов в ComboBox
     */
    public static void loadMarkets(ComboBox<String> comboBox, List<PolymarketMarketRow> markets) {
        comboBox.getItems().addAll(markets.stream().map(PolymarketMarketRow::displayLabel).toList());
    }

    /**
     * Завершение работы модуля
     */
    public static void shutdown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
        executor = null;
    }
}
