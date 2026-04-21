//src/main/java/com/alex/andreiev/bn/gridbot/modules/NotificationModule.java
package modules;

import io.reactivex.rxjava3.subjects.PublishSubject;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

/**
 * Модуль для обработки уведомлений в приложении
 */
@Log4j2
public class NotificationModule {

    @Getter
    private static final PublishSubject<LogEventModule> observable = PublishSubject.create();

    /**
     * Обработка информационного сообщения
     */
    public static void handleInfo(String message) {
        log.info(message);
        notifyInfo(message);
    }

    /**
     * Добавляет строку в нижнюю панель статуса (как у {@link #handleInfo}), без записи в лог.
     * Используйте, если сообщение уже залогировано через {@code log.info} в своём классе.
     */
    public static void appendStatusInfo(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        notifyInfo(message);
    }

    /**
     * Обработка ошибки
     */
    public static void handleError(String message, boolean showDialog) {
        log.error(message);
        notifyError(message);
        if (showDialog) {
            showCustomErrorDialog("Error", message);
        }
    }

    /**
     * Обработка предупреждения
     */
    public static void handleWarning(String message, boolean showDialog) {
        log.warn(message);
        notifyWarning(message);
        if (showDialog) {
            showCustomWarningDialog("Warning", message);
        }
    }

    /**
     * Уведомление о создании ордера (упрощенная версия)
     */
    public static void notifyOrderCreated(String orderInfo) {
        var message = String.format("Order has been created: %s", orderInfo);
        log.info(message);
        notifyInfo(message);
    }

    /**
     * Уведомление об изменении статуса ордера (упрощенная версия)
     */
    public static void notifyOrderStatusChanged(String orderInfo, String oldStatus, String newStatus) {
        var message = String.format("Order status changed from %s to %s: %s", 
            oldStatus, newStatus, orderInfo);
        log.info(message);
        notifyInfo(message);
    }

    private static void notifyInfo(String message) {
        observable.onNext(new LogEventModule(LogEventModule.LogType.INFO, message));
    }

    private static void notifyWarning(String message) {
        observable.onNext(new LogEventModule(LogEventModule.LogType.WARN, message));
    }

    private static void notifyError(String message) {
        observable.onNext(new LogEventModule(LogEventModule.LogType.ERROR, message));
    }

    private static void showCustomErrorDialog(String title, String content) {
        showCustomDialog(title, content, Color.web("#FF6B6B"));
    }

    private static void showCustomWarningDialog(String title, String content) {
        showCustomDialog(title, content, Color.web("#1BB394"));
    }

    private static void showCustomDialog(String title, String content, Color titleColor) {
        VBox dialogRoot = new VBox(10);
        dialogRoot.setPadding(new Insets(15));
        dialogRoot.setStyle("-fx-background-color: #121212; -fx-border-color: #EEEEEE; -fx-border-width: 1; -fx-background-radius: 11; -fx-border-radius: 11;");
        dialogRoot.setPrefWidth(400);
        dialogRoot.setMaxWidth(400);
        
        Label titleLabel = new Label(title);
        titleLabel.setTextFill(titleColor);
        titleLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 14));
        
        Label contentLabel = new Label(content);
        contentLabel.setTextFill(Color.WHITE);
        contentLabel.setWrapText(true);
        contentLabel.setMaxWidth(370);
        contentLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
        
        Button closeButton = new Button("OK");
        closeButton.setId("btnOk");
        closeButton.setMinWidth(70.0);
        closeButton.setPrefWidth(70.0);
        closeButton.setMnemonicParsing(false);
        closeButton.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter'; -fx-font-size: 12px;");
        closeButton.setOnMouseEntered(e -> closeButton.setStyle("-fx-background-color: #1DAA8E; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter'; -fx-font-size: 12px;"));
        closeButton.setOnMouseExited(e -> closeButton.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter'; -fx-font-size: 12px;"));
        
        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(closeButton);
        
        dialogRoot.getChildren().addAll(titleLabel, contentLabel, buttonBox);
        
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.TRANSPARENT);
        dialogStage.setResizable(false);
        
        Scene scene = new Scene(dialogRoot);
        scene.setFill(Color.TRANSPARENT);
        dialogStage.setScene(scene);
        
        closeButton.setOnAction(e -> dialogStage.close());
        
        dialogStage.showAndWait();
    }

    /**
     * Класс события лога
     */
    public static class LogEventModule {
        private final LogType type;
        private final String message;

        public LogEventModule(LogType type, String message) {
            this.type = type;
            this.message = message;
        }

        public LogType getType() {
            return type;
        }

        public String getMessage() {
            return message;
        }

        public enum LogType {
            INFO,
            WARN,
            ERROR
        }
    }
}