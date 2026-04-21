//src/main/java/com/alex/andreiev/bn/gridbot/modules/HelpTooltipModule.java
package modules;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Модуль для создания и настройки подсказок в настройках
 */
public class HelpTooltipModule {
    
    /**
     * Настройка подсказки для Bot Price Check Timeout
     */
    public static void setupBotTimeoutTooltip(Label helpLabel, Stage parentStage) {
        helpLabel.setText("?");
        helpLabel.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");
        
        String helpText = 
            "BOT_PRICE_CHECK_TIMEOUT is the time interval (in milliseconds) after which the bot refreshes the midpoint price from Polymarket CLOB. " +
            "The smaller this value, the more often the bot receives price updates, but it also increases API load. " +
            "A value of 4500 m means that the bot will request the price for women in 4.5 seconds.";
        
        Tooltip tooltip = new Tooltip(helpText);
        tooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpLabel, tooltip);
        
        helpLabel.setOnMouseClicked(event -> {
            showHelpDialog("Bot Price Check Timeout", helpText, parentStage);
        });
    }
    
    /**
     * Настройка подсказки для Order Status Check Timeout
     */
    public static void setupOrderTimeoutTooltip(Label helpLabel, Stage parentStage) {
        helpLabel.setText("?");
        helpLabel.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");
        
        String helpText = 
            "ORDER_STATUS_CHECK_TIMEOUT is the time interval (in milliseconds) after which the bot checks the status of orders placed on the exchange. " +
            "The smaller this value, the faster the bot learns about changes in the order status (for example, about their execution), " +
            "but again the load on the API increases. The value 4500 ms means checking every 4.5 seconds.";
        
        Tooltip tooltip = new Tooltip(helpText);
        tooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpLabel, tooltip);
        
        helpLabel.setOnMouseClicked(event -> {
            showHelpDialog("Order Status Check Timeout", helpText, parentStage);
        });
    }
    
    /**
     * Настройка подсказки для Bot Token (Telegram)
     */
    public static void setupBotTokenTooltip(Label helpLabel, Stage parentStage) {
        helpLabel.setText("?");
        helpLabel.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");

        String helpText =
            "Bot Token — это уникальный токен вашего Telegram-бота, который используется для отправки уведомлений.\n\n" +
            "Как получить:\n" +
            "1. Откройте Telegram и найдите @BotFather\n" +
            "2. Напишите /newbot и следуйте инструкциям\n" +
            "3. BotFather выдаст токен вида:\n   7123456789:AAFxxxxxxxxxxxxxxxx";

        Tooltip tooltip = new Tooltip(helpText);
        tooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpLabel, tooltip);

        helpLabel.setOnMouseClicked(event -> {
            showTelegramHelpDialog(
                "Bot Token",
                "Bot Token — это уникальный токен вашего Telegram-бота,\nкоторый используется для отправки уведомлений.",
                new String[]{
                    "Как получить:",
                    "1. Откройте Telegram и найдите"
                },
                "@BotFather",
                new String[]{
                    "2. Напишите /newbot и следуйте инструкциям",
                    "3. BotFather выдаст токен вида:\n    7123456789:AAFxxxxxxxxxxxxxxxx"
                },
                parentStage
            );
        });
    }

    /**
     * Настройка подсказки для Chat ID (Telegram)
     */
    public static void setupChatIdTooltip(Label helpLabel, Stage parentStage) {
        helpLabel.setText("?");
        helpLabel.setStyle("-fx-text-fill: #1BB394; -fx-font-weight: bold; -fx-cursor: hand;");

        String helpText =
            "Chat ID — это ваш уникальный идентификатор чата в Telegram.\n\n" +
            "Как получить:\n" +
            "1. Откройте Telegram и найдите @userinfobot\n" +
            "2. Напишите ему /start\n" +
            "3. Он ответит вашим Id: 123456789 — это и есть Chat ID";

        Tooltip tooltip = new Tooltip(helpText);
        tooltip.setStyle("-fx-background-color: #121212; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-family: 'Inter';");
        Tooltip.install(helpLabel, tooltip);

        helpLabel.setOnMouseClicked(event -> {
            showTelegramHelpDialog(
                "Chat ID",
                "Chat ID — это ваш уникальный идентификатор чата в Telegram.",
                new String[]{
                    "Как получить:",
                    "1. Откройте Telegram и найдите"
                },
                "@userinfobot",
                new String[]{
                    "2. Напишите ему /start",
                    "3. Он ответит вашим Id: 123456789 — это и есть Chat ID"
                },
                parentStage
            );
        });
    }

    /**
     * Отображение диалога с подсказкой
     */
    private static void showHelpDialog(String title, String content, Stage parentStage) {
        VBox dialogRoot = new VBox(10);
        dialogRoot.setPadding(new Insets(15));
        dialogRoot.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
        dialogRoot.setPrefWidth(400);
        
        // Заголовок
        Label titleLabel = new Label(title);
        titleLabel.setTextFill(Color.web("#1BB394"));
        titleLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 14));
        
        // Содержимое
        Label contentLabel = new Label(content);
        contentLabel.setTextFill(Color.WHITE);
        contentLabel.setWrapText(true);
        contentLabel.setMaxWidth(370);
        contentLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
        
        // Кнопка закрытия
        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter';");
        
        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(closeButton);
        
        dialogRoot.getChildren().addAll(titleLabel, contentLabel, buttonBox);
        
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.UNDECORATED);
        dialogStage.setResizable(false);
        
        Scene scene = new Scene(dialogRoot);
        dialogStage.setScene(scene);
        
        closeButton.setOnAction(e -> dialogStage.close());
        
        dialogStage.show();
        
        // Центрирование
        double centerX = parentStage.getX() + (parentStage.getWidth() / 2);
        double centerY = parentStage.getY() + (parentStage.getHeight() / 2);
        
        dialogStage.setX(centerX - (dialogStage.getWidth() / 2));
        dialogStage.setY(centerY - (dialogStage.getHeight() / 2));
        
        // Обработчики перемещения родительского окна
        parentStage.xProperty().addListener((obs, oldVal, newVal) -> {
            double newCenterX = newVal.doubleValue() + (parentStage.getWidth() / 2);
            dialogStage.setX(newCenterX - (dialogStage.getWidth() / 2));
        });
        
        parentStage.yProperty().addListener((obs, oldVal, newVal) -> {
            double newCenterY = newVal.doubleValue() + (parentStage.getHeight() / 2);
            dialogStage.setY(newCenterY - (dialogStage.getHeight() / 2));
        });
        
        // Блокировка перетаскивания диалога
        scene.setOnMousePressed(event -> event.consume());
        scene.setOnMouseDragged(event -> event.consume());
    }

    /**
     * Диалог с кнопкой копирования для @username (для Telegram-подсказок)
     */
    private static void showTelegramHelpDialog(String title, String description,
                                               String[] stepsBefore, String copyableUsername,
                                               String[] stepsAfter, Stage parentStage) {
        VBox dialogRoot = new VBox(8);
        dialogRoot.setPadding(new Insets(15));
        dialogRoot.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
        dialogRoot.setPrefWidth(400);

        Label titleLabel = new Label(title);
        titleLabel.setTextFill(Color.web("#1BB394"));
        titleLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 14));

        Label descLabel = new Label(description);
        descLabel.setTextFill(Color.WHITE);
        descLabel.setWrapText(true);
        descLabel.setMaxWidth(370);
        descLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 12));

        dialogRoot.getChildren().addAll(titleLabel, descLabel);

        for (String step : stepsBefore) {
            Label lbl = new Label(step);
            lbl.setTextFill(Color.WHITE);
            lbl.setWrapText(true);
            lbl.setMaxWidth(370);
            lbl.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
            dialogRoot.getChildren().add(lbl);
        }

        dialogRoot.getChildren().add(createCopyRow(copyableUsername));

        for (String step : stepsAfter) {
            Label lbl = new Label(step);
            lbl.setTextFill(Color.WHITE);
            lbl.setWrapText(true);
            lbl.setMaxWidth(370);
            lbl.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
            dialogRoot.getChildren().add(lbl);
        }

        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #1BB394; -fx-text-fill: white; -fx-background-radius: 5; -fx-font-family: 'Inter';");

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(6, 0, 0, 0));
        buttonBox.getChildren().add(closeButton);
        dialogRoot.getChildren().add(buttonBox);

        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.UNDECORATED);
        dialogStage.setResizable(false);

        Scene scene = new Scene(dialogRoot);
        dialogStage.setScene(scene);

        closeButton.setOnAction(e -> dialogStage.close());

        dialogStage.show();

        double centerX = parentStage.getX() + (parentStage.getWidth() / 2);
        double centerY = parentStage.getY() + (parentStage.getHeight() / 2);
        dialogStage.setX(centerX - (dialogStage.getWidth() / 2));
        dialogStage.setY(centerY - (dialogStage.getHeight() / 2));

        parentStage.xProperty().addListener((obs, oldVal, newVal) -> {
            double newCenterX = newVal.doubleValue() + (parentStage.getWidth() / 2);
            dialogStage.setX(newCenterX - (dialogStage.getWidth() / 2));
        });

        parentStage.yProperty().addListener((obs, oldVal, newVal) -> {
            double newCenterY = newVal.doubleValue() + (parentStage.getHeight() / 2);
            dialogStage.setY(newCenterY - (dialogStage.getHeight() / 2));
        });

        scene.setOnMousePressed(event -> event.consume());
        scene.setOnMouseDragged(event -> event.consume());
    }

    /**
     * Строка с @username и кнопкой копирования
     */
    private static HBox createCopyRow(String username) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 12));

        Label usernameLabel = new Label(username);
        usernameLabel.setTextFill(Color.web("#29B6F6"));
        usernameLabel.setFont(Font.font("Inter", FontWeight.NORMAL, 12));
        usernameLabel.setStyle(
            "-fx-background-color: #1E1E1E;" +
            "-fx-border-color: #333333;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 3;" +
            "-fx-background-radius: 3;" +
            "-fx-padding: 2 6 2 6;"
        );

        Button copyBtn = new Button("⎘");
        copyBtn.setStyle(
            "-fx-background-color: #1E1E1E;" +
            "-fx-text-fill: #AAAAAA;" +
            "-fx-border-color: #333333;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 3;" +
            "-fx-background-radius: 3;" +
            "-fx-cursor: hand;" +
            "-fx-font-size: 13px;" +
            "-fx-padding: 1 6 1 6;"
        );
        Tooltip.install(copyBtn, new Tooltip("Копировать " + username));

        copyBtn.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(username);
            Clipboard.getSystemClipboard().setContent(content);

            copyBtn.setText("✓");
            copyBtn.setStyle(
                "-fx-background-color: #1E1E1E;" +
                "-fx-text-fill: #1BB394;" +
                "-fx-border-color: #1BB394;" +
                "-fx-border-width: 1;" +
                "-fx-border-radius: 3;" +
                "-fx-background-radius: 3;" +
                "-fx-cursor: hand;" +
                "-fx-font-size: 13px;" +
                "-fx-padding: 1 6 1 6;"
            );

            new Thread(() -> {
                try { Thread.sleep(1500); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
                javafx.application.Platform.runLater(() -> {
                    copyBtn.setText("⎘");
                    copyBtn.setStyle(
                        "-fx-background-color: #1E1E1E;" +
                        "-fx-text-fill: #AAAAAA;" +
                        "-fx-border-color: #333333;" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 3;" +
                        "-fx-background-radius: 3;" +
                        "-fx-cursor: hand;" +
                        "-fx-font-size: 13px;" +
                        "-fx-padding: 1 6 1 6;"
                    );
                });
            }).start();
        });

        row.getChildren().addAll(usernameLabel, copyBtn);
        return row;
    }
}