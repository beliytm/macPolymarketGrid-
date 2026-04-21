// 📌 Модуль Telegram — полностью изолирован от остального кода
package modules;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import com.alex.andreiev.bn.gridbot.BNGridBot;
import com.alex.andreiev.bn.gridbot.controller.TelegramController;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class TelegramModule {

    private static class Delta {
        double x, y;
    }

    public static void openTelegramWindow(AppConfigurationServiceModule appConfigurationService) {
        try {
            FXMLLoader loader = new FXMLLoader(BNGridBot.class.getResource("telegram.fxml"));
            loader.setController(new TelegramController(appConfigurationService));
            Parent content = loader.load();

            HBox titleBar = createTitleBar();
            applyContentStyles(content);

            VBox root = new VBox();
            root.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
            root.getChildren().addAll(titleBar, content);

            Scene scene = new Scene(root);
            Stage stage = new Stage();
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setResizable(false);
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);

            setupEventHandlers(titleBar, stage);

            stage.showAndWait();

        } catch (Exception e) {
            log.error("Telegram: failed to open: {}", e.getMessage(), e);
            NotificationModule.handleError("Failed to open Telegram window: " + e.getMessage(), false);
        }
    }

    private static HBox createTitleBar() {
        HBox titleBar = new HBox();
        titleBar.setStyle("-fx-background-color: #121212; -fx-padding: 5 10 5 10;");
        titleBar.setPrefHeight(30);
        titleBar.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label("Telegram");
        titleLabel.setTextFill(javafx.scene.paint.Color.web("#1BB394"));
        titleLabel.setStyle("-fx-font-family: 'Inter'; -fx-font-weight: normal;");

        Button closeButton = new Button("✕");
        closeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        titleBar.getChildren().addAll(titleLabel, spacer, closeButton);
        return titleBar;
    }

    private static void applyContentStyles(Parent content) {
        for (Node node : content.lookupAll("Label")) {
            if (node instanceof Label label) {
                label.setTextFill(javafx.scene.paint.Color.WHITE);
            }
        }
        for (Node node : content.lookupAll("TextField")) {
            if (node instanceof TextField textField) {
                textField.setStyle(textField.getStyle() +
                    "; -fx-background-color: #121212; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7; " +
                    "-fx-border-color: #444444; -fx-border-width: 1;");
            }
        }
        for (Node node : content.lookupAll("Button")) {
            if (node instanceof Button button) {
                button.setStyle(button.getStyle() +
                    "; -fx-background-color: #1BB394; -fx-text-fill: white; " +
                    "-fx-background-radius: 7; -fx-border-radius: 7;");
            }
        }
    }

    private static void setupEventHandlers(HBox titleBar, Stage stage) {
        Button closeButton = (Button) titleBar.getChildren().get(2);
        closeButton.setOnAction(e -> stage.close());

        final Delta dragDelta = new Delta();
        titleBar.setOnMousePressed(mouseEvent -> {
            dragDelta.x = stage.getX() - mouseEvent.getScreenX();
            dragDelta.y = stage.getY() - mouseEvent.getScreenY();
        });
        titleBar.setOnMouseDragged(mouseEvent -> {
            stage.setX(mouseEvent.getScreenX() + dragDelta.x);
            stage.setY(mouseEvent.getScreenY() + dragDelta.y);
        });
    }
}
