//src/main/java/com/alex/andreiev/bn/gridbot/BNGridBot.java
package com.alex.andreiev.bn.gridbot;

import java.io.IOException;

import com.alex.andreiev.bn.gridbot.controller.DualAccountShellController;

import modules.NotificationModule;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class BNGridBot extends Application {

    private double xOffset;
    private double yOffset;
    private DualAccountShellController dualAccountShellController;

    public static void main(String[] args) {
        log.info("Launching the app...");
        launch();
    }

    @Override
    public void start(Stage stage) throws IOException {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(BNGridBot.class.getResource("dualAccountShell.fxml"));
            Parent root = fxmlLoader.load();
            dualAccountShellController = fxmlLoader.getController();

            applyFontToAllNodes(root, "Verdana", -1.0);
            applyRoundedCornersToContainers(root, 11);

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);

            stage.initStyle(StageStyle.TRANSPARENT);
            stage.setTitle("Grid bot");
            stage.setScene(scene);

            double dragBand = 72;
            scene.setOnMousePressed(event -> {
                if (event.getSceneY() < dragBand) {
                    xOffset = event.getSceneX();
                    yOffset = event.getSceneY();
                } else {
                    xOffset = 0;
                    yOffset = 0;
                }
            });
            scene.setOnMouseDragged(event -> {
                if (yOffset > 0 && yOffset < dragBand && xOffset > 0) {
                    stage.setX(event.getScreenX() - xOffset);
                    stage.setY(event.getScreenY() - yOffset);
                }
            });

            ScreenDiagnostics.logAllScreens("before_show");
            ScreenDiagnostics.applyReasonableInitialBounds(stage, root);

            stage.show();

            Platform.runLater(() -> {
                ScreenDiagnostics.logAllScreens("after_show");
                log.info("[Screen] after_show stageWxH={}x{} at {},{} sceneWxH={}x{} outputScaleX={} outputScaleY={}",
                    stage.getWidth(), stage.getHeight(), stage.getX(), stage.getY(),
                    scene.getWidth(), scene.getHeight(),
                    stage.getOutputScaleX(), stage.getOutputScaleY());
            });

        } catch (Exception e) {
            log.error("Failed to start UI", e);
            NotificationModule.handleError(e.getMessage() != null ? e.getMessage() : e.toString(), true);
        }
    }

    @Override
    public void stop() {
        if (dualAccountShellController != null) {
            dualAccountShellController.cleanupAll();
        }
    }

    private void applyFontToAllNodes(Parent root, String fontFamily, double fontSize) {
        Font font = (fontSize > 0)
                    ? Font.font(fontFamily, fontSize)
                    : Font.font(fontFamily);

        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof Labeled) {
                ((Labeled) node).setFont(font);
            } else if (node instanceof TextInputControl) {
                ((TextInputControl) node).setFont(font);
            }

            if (node instanceof Parent) {
                applyFontToAllNodes((Parent) node, fontFamily, fontSize);
            }
        }
    }

    private void applyRoundedCornersToContainers(Parent root, int radius) {
        findAndStyleMainContainers(root, radius);
    }

    /** Как в исходном однооконном приложении: основной тёмный {@link BorderPane} из main.fxml (у каждой вкладки свой). */
    private void findAndStyleMainContainers(Parent parent, int radius) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof BorderPane borderPane) {
                Region region = borderPane;
                String style = region.getStyle();
                if (style == null) {
                    style = "";
                }
                if (style.contains("-fx-background-color: #121212")
                    || style.contains("-fx-background-color: rgba(18, 18, 18")) {
                    String cornerStyle = String.format(
                        "-fx-background-radius: %d; -fx-border-radius: %d;", radius, radius);
                    region.setStyle(style + "; " + cornerStyle);
                }
            }
            if (node instanceof Parent p) {
                findAndStyleMainContainers(p, radius);
            }
        }
    }
}
