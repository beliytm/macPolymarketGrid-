package com.alex.andreiev.bn.gridbot.controller;

import modules.AppConfigurationServiceModule;
import modules.HelpTooltipModule;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TelegramController {

    private final AppConfigurationServiceModule appConfigurationService;

    @FXML private TextField txtFldBotToken;
    @FXML private TextField txtFldChatId;
    @FXML private Label helpBotToken;
    @FXML private Label helpChatId;

    public void initialize() {
        String token = appConfigurationService.getTelegramBotToken();
        if (token != null) txtFldBotToken.setText(token);

        String chatId = appConfigurationService.getTelegramChatId();
        if (chatId != null) txtFldChatId.setText(chatId);

        setupHelpTooltipsWhenReady();
    }

    private void setupHelpTooltipsWhenReady() {
        txtFldBotToken.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((windowObservable, oldWindow, newWindow) -> {
                    if (newWindow instanceof Stage parentStage) {
                        HelpTooltipModule.setupBotTokenTooltip(helpBotToken, parentStage);
                        HelpTooltipModule.setupChatIdTooltip(helpChatId, parentStage);
                    }
                });
            }
        });
    }

    @FXML protected void onOkClick() {
        appConfigurationService.setTelegramBotToken(txtFldBotToken.getText());
        appConfigurationService.setTelegramChatId(txtFldChatId.getText());
        closeWindow();
    }

    @FXML protected void onCloseClick() {
        closeWindow();
    }

    private void closeWindow() {
        ((Stage) txtFldBotToken.getScene().getWindow()).close();
    }
}
