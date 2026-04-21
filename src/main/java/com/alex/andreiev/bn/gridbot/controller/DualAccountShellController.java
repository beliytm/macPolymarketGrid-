package com.alex.andreiev.bn.gridbot.controller;

import com.alex.andreiev.bn.gridbot.AccountUiScope;
import com.alex.andreiev.bn.gridbot.BNGridBot;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import lombok.extern.log4j.Log4j2;
import modules.NotificationModule;

import java.io.IOException;

/**
 * Два полных main.fxml в одном {@link StackPane}; переключатель аккаунтов встроен в строку под
 * заголовком «GridBot» (см. {@link MainController#getAccountSwitcherRow()}), без верхнего TabPane.
 */
@Log4j2
public class DualAccountShellController {

    private static final String TOGGLE_OFF = "-fx-background-color: #121212; -fx-text-fill: white; "
        + "-fx-border-color: #AAAAAA; -fx-border-width: 1; -fx-border-radius: 3; -fx-background-radius: 3; "
        + "-fx-padding: 6 12 6 12; -fx-cursor: hand;";
    private static final String TOGGLE_ON = "-fx-background-color: #1BB394; -fx-text-fill: white; "
        + "-fx-border-color: #FFFFFF; -fx-border-width: 1; -fx-border-radius: 3; -fx-background-radius: 3; "
        + "-fx-padding: 6 12 6 12; -fx-cursor: hand;";

    @FXML private StackPane accountViewsStack;

    private MainController mainController1;
    private MainController mainController2;
    private Region mainRoot1;
    private Region mainRoot2;

    private final HBox accountSwitcherBar = new HBox(8);
    private final ToggleButton tbAcc1 = new ToggleButton("Аккаунт 1 — db/.db");
    private final ToggleButton tbAcc2 = new ToggleButton("Аккаунт 2 — db/secondary.db");
    private final ToggleGroup accountToggleGroup = new ToggleGroup();

    @FXML
    void initialize() {
        log.info("[DualAccountShell] initialize stack={}", accountViewsStack != null);
        accountSwitcherBar.setAlignment(Pos.CENTER_LEFT);
        tbAcc1.setToggleGroup(accountToggleGroup);
        tbAcc2.setToggleGroup(accountToggleGroup);
        tbAcc1.setMinHeight(28);
        tbAcc2.setMinHeight(28);
        tbAcc2.setDisable(true);
        accountSwitcherBar.getChildren().addAll(tbAcc1, tbAcc2);
        accountToggleGroup.selectedToggleProperty().addListener((obs, prev, sel) -> {
            if (sel == tbAcc1) {
                showAccount(0);
            } else if (sel == tbAcc2) {
                showAccount(1);
            }
        });

        try {
            embedMain(accountViewsStack, AccountUiScope.PRIMARY_DATABASE_PATH, true);
        } catch (IOException e) {
            log.error("[DualAccountShell] Аккаунт 1: не удалось загрузить main.fxml", e);
            NotificationModule.handleError("Аккаунт 1: " + e.getMessage(), true);
            return;
        }
        tbAcc1.setSelected(true);
        applyToggleStyles();
        showAccount(0);

        Platform.runLater(() -> {
            try {
                embedMain(accountViewsStack, AccountUiScope.SECONDARY_DATABASE_PATH, false);
                tbAcc2.setDisable(false);
            } catch (IOException e) {
                log.error("[DualAccountShell] Аккаунт 2: не удалось загрузить main.fxml", e);
                NotificationModule.handleError("Аккаунт 2: " + e.getMessage(), true);
            }
            logLayoutSnapshot("after account2 embed");
        });
    }

    private void logLayoutSnapshot(String phase) {
        if (accountViewsStack == null) {
            return;
        }
        Platform.runLater(() -> {
            accountViewsStack.applyCss();
            accountViewsStack.layout();
            log.info("[DualAccountShell] {}: scene={} stackW={} stackH={} root1W={} root2W={} acc={}",
                phase,
                accountViewsStack.getScene() != null,
                accountViewsStack.getWidth(),
                accountViewsStack.getHeight(),
                mainRoot1 != null ? mainRoot1.getWidth() : -1,
                mainRoot2 != null ? mainRoot2.getWidth() : -1,
                accountToggleGroup.getSelectedToggle() == tbAcc1 ? 0 : 1);
        });
    }

    private void embedMain(StackPane stack, String databasePath, boolean isPrimary) throws IOException {
        log.info("[DualAccountShell] embedMain start: primary={} db={}", isPrimary, databasePath);
        FXMLLoader loader = new FXMLLoader(BNGridBot.class.getResource("main.fxml"));
        MainController controller = new MainController(databasePath);
        loader.setController(controller);
        Parent loaded = loader.load();
        if (!(loaded instanceof Region region)) {
            throw new IOException("main.fxml root must be Region");
        }
        region.setMinSize(0, 0);
        StackPane.setAlignment(loaded, Pos.TOP_LEFT);
        region.prefWidthProperty().bind(stack.widthProperty());
        region.prefHeightProperty().bind(stack.heightProperty());
        region.maxWidthProperty().bind(stack.widthProperty());
        region.maxHeightProperty().bind(stack.heightProperty());
        region.setVisible(isPrimary);
        region.setManaged(isPrimary);
        stack.getChildren().add(loaded);

        if (isPrimary) {
            mainController1 = controller;
            mainRoot1 = region;
        } else {
            mainController2 = controller;
            mainRoot2 = region;
        }

        Platform.runLater(() -> log.info(
            "[DualAccountShell] embedMain done: primary={} db={} stack children={}",
            isPrimary, databasePath, stack.getChildren().size()));

        if (isPrimary) {
            Platform.runLater(() -> logLayoutSnapshot("after account1 embed"));
        }
    }

    private void showAccount(int index) {
        if (index == 1 && mainController2 == null) {
            tbAcc1.setSelected(true);
            return;
        }
        if (mainRoot1 != null) {
            boolean v = index == 0;
            mainRoot1.setVisible(v);
            mainRoot1.setManaged(v);
            if (v) {
                mainRoot1.toFront();
            }
        }
        if (mainRoot2 != null) {
            boolean v = index == 1;
            mainRoot2.setVisible(v);
            mainRoot2.setManaged(v);
            if (v) {
                mainRoot2.toFront();
            }
        }
        MainController active = index == 0 ? mainController1 : mainController2;
        if (active != null) {
            attachSwitcherTo(active);
        }
        applyToggleStyles();
    }

    private void attachSwitcherTo(MainController active) {
        if (active == null || active.getAccountSwitcherRow() == null) {
            return;
        }
        if (mainController1 != null && mainController1.getAccountSwitcherRow() != null
            && mainController1.getAccountSwitcherRow() != active.getAccountSwitcherRow()) {
            clearSwitcherRow(mainController1);
        }
        if (mainController2 != null && mainController2.getAccountSwitcherRow() != null
            && mainController2.getAccountSwitcherRow() != active.getAccountSwitcherRow()) {
            clearSwitcherRow(mainController2);
        }
        HBox row = active.getAccountSwitcherRow();
        row.getChildren().setAll(accountSwitcherBar);
        row.setVisible(true);
        row.setManaged(true);
    }

    private void clearSwitcherRow(MainController c) {
        HBox row = c.getAccountSwitcherRow();
        if (row == null) {
            return;
        }
        row.getChildren().remove(accountSwitcherBar);
        row.setVisible(false);
        row.setManaged(false);
    }

    private void applyToggleStyles() {
        boolean first = tbAcc1.isSelected();
        tbAcc1.setStyle(first ? TOGGLE_ON : TOGGLE_OFF);
        tbAcc2.setStyle(!first ? TOGGLE_ON : TOGGLE_OFF);
    }

    public void cleanupAll() {
        if (mainController1 != null) {
            mainController1.cleanupResources();
        }
        if (mainController2 != null) {
            mainController2.cleanupResources();
        }
    }
}
