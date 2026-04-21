//src/main/java/com/alex/andreiev/bn/gridbot/modules/NotificationSubscriptionModule.java
package modules;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import io.reactivex.rxjava3.disposables.Disposable;
import lombok.extern.log4j.Log4j2;

/**
 * Подписка на общий поток уведомлений; в режиме двух аккаунтов обновляет несколько ListView.
 */
@Log4j2
public class NotificationSubscriptionModule {

    private static final List<ListView<String>> statusListViews = new CopyOnWriteArrayList<>();
    private static Disposable notificationSubscription;
    private static boolean copyEffectActive = false;

    private static void setupCopyOnClick(ListView<String> listView) {
        listView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        listView.getSelectionModel().clearSelection();
        listView.setFocusTraversable(false);

        listView.setCellFactory(lv -> {
            javafx.scene.control.ListCell<String> cell = new javafx.scene.control.ListCell<String>() {
                private final javafx.scene.control.Label textLabel = new javafx.scene.control.Label();
                private final javafx.scene.control.Label copyLabel = new javafx.scene.control.Label(" ⧉");
                private final javafx.scene.layout.HBox hbox = new javafx.scene.layout.HBox();

                {
                    copyLabel.setStyle("-fx-text-fill: #1BB394; -fx-cursor: hand;");
                    textLabel.setStyle("-fx-text-fill: white;");
                    textLabel.setWrapText(true);
                    textLabel.setMinWidth(0);
                    textLabel.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(textLabel, Priority.ALWAYS);
                    hbox.getChildren().addAll(textLabel, copyLabel);
                    hbox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    copyLabel.setOnMouseClicked(event -> {
                        event.consume();

                        if (copyEffectActive) {
                            return;
                        }

                        javafx.animation.ScaleTransition scaleTransition =
                            new javafx.animation.ScaleTransition(javafx.util.Duration.millis(100), copyLabel);
                        scaleTransition.setFromX(1.0);
                        scaleTransition.setFromY(1.0);
                        scaleTransition.setToX(1.3);
                        scaleTransition.setToY(1.3);
                        scaleTransition.setAutoReverse(true);
                        scaleTransition.setCycleCount(2);
                        scaleTransition.play();

                        String textToCopy = textLabel.getText();
                        final Clipboard clipboard = Clipboard.getSystemClipboard();
                        final ClipboardContent content = new ClipboardContent();
                        content.putString(textToCopy);
                        clipboard.setContent(content);

                        showCellCopyEffect(this);

                        log.info("Log line copied to clipboard: {}", textToCopy);
                    });

                    setOnMouseClicked(event -> event.consume());
                }

                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        String cleanText = item.replace(" ⧉", "").replace("⧉", "");
                        textLabel.setText(cleanText);
                        setGraphic(hbox);
                        setText(null);
                    }
                }
            };

            return cell;
        });
    }

    private static void showCellCopyEffect(javafx.scene.control.ListCell<String> cell) {
        if (copyEffectActive) {
            return;
        }

        copyEffectActive = true;

        String originalStyle = cell.getStyle();

        cell.setStyle(originalStyle + "; -fx-background-color: rgba(27, 179, 148, 0.3); -fx-background-radius: 3px;");

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.millis(300), e -> {
                cell.setStyle(originalStyle);
                copyEffectActive = false;
            })
        );
        timeline.play();

        Platform.runLater(() -> {
            ListView<String> listView = cell.getListView();
            if (listView == null) {
                return;
            }
            ObservableList<String> items = listView.getItems();
            String copyMessage = String.format("%s [%s] %s ⧉",
                CommonUtilsModule.dateFormatter.format(Instant.now()),
                "INFO",
                "Строка скопирована в буфер обмена");

            items.addFirst(copyMessage);

            javafx.animation.Timeline removeTimeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), ev -> items.remove(copyMessage))
            );
            removeTimeline.play();
        });
    }

    /** Копирует лог из указанного списка статуса (своего аккаунта). */
    public static void copyEntireStatusLogToClipboard(ListView<String> targetListView) {
        if (targetListView == null) {
            return;
        }
        ObservableList<String> items = targetListView.getItems();
        if (items == null || items.isEmpty()) {
            NotificationModule.handleInfo("Лог пуст");
            return;
        }
        String text = items.stream()
            .map(NotificationSubscriptionModule::stripCopyGlyph)
            .collect(Collectors.joining("\n"));
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        NotificationModule.handleInfo("Скопировано строк лога: " + items.size());
    }

    private static String stripCopyGlyph(String line) {
        if (line == null) {
            return "";
        }
        return line.replace(" ⧉", "").replace("⧉", "").trim();
    }

    /**
     * Регистрирует ListView статуса аккаунта. Несколько панелей получают одни и те же сообщения.
     */
    public static void setupNotificationSubscription(ListView<String> lvStatus) {
        if (lvStatus == null) {
            return;
        }
        if (!statusListViews.contains(lvStatus)) {
            setupCopyOnClick(lvStatus);
            statusListViews.add(lvStatus);
        }
        ensureSharedSubscription();
        Platform.runLater(() -> lvStatus.getItems().addFirst(String.format("%s [%s] %s ⧉",
            CommonUtilsModule.dateFormatter.format(Instant.now()),
            "INFO",
            "Приложение запущено. Пожалуйста, подключитесь к Polymarket.")));
    }

    /** Убирает список из рассылки (при закрытии аккаунта / очистке). */
    public static void unregisterStatusListView(ListView<String> lvStatus) {
        if (lvStatus == null) {
            return;
        }
        statusListViews.remove(lvStatus);
        if (statusListViews.isEmpty()) {
            cancelNotificationSubscription();
        }
    }

    private static void ensureSharedSubscription() {
        if (notificationSubscription != null && !notificationSubscription.isDisposed()) {
            return;
        }
        copyEffectActive = false;
        notificationSubscription = NotificationModule.getObservable()
            .doOnError(e -> NotificationModule.handleError(e.getMessage(), false))
            .subscribe(e -> Platform.runLater(() -> {
                String message = String.format("%s [%s] %s ⧉",
                    CommonUtilsModule.dateFormatter.format(Instant.now()),
                    e.getType().name(),
                    e.getMessage());
                for (ListView<String> lv : statusListViews) {
                    try {
                        var items = lv.getItems();
                        items.addFirst(message);
                        if (items.size() > 1200) {
                            items.remove(600, items.size() - 1);
                        }
                        lv.refresh();
                    } catch (Exception ex) {
                        log.error("NotificationSubscription: {}", ex.getMessage());
                    }
                }
            }));
    }

    public static void cancelNotificationSubscription() {
        if (notificationSubscription != null && !notificationSubscription.isDisposed()) {
            notificationSubscription.dispose();
            notificationSubscription = null;
        }
        statusListViews.clear();
        copyEffectActive = false;
    }

    public static boolean isSubscriptionActive() {
        return notificationSubscription != null && !notificationSubscription.isDisposed();
    }
}
