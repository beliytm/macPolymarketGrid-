//src/main/java/com/alex/andreiev/bn/gridbot/core/SettingsController.java
// 📌 Контроллер теперь только делегирует к модулю - ВСЯ логика перенесена
package com.alex.andreiev.bn.gridbot.controller;

import modules.AppConfigurationServiceModule;
import modules.ConnectionManagerModule;
import modules.SettingsControllerModule;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class SettingsController {

    private final AppConfigurationServiceModule appConfigurationService;
    private final ConnectionManagerModule connectionManager;
    private SettingsControllerModule module;

    public SettingsController(AppConfigurationServiceModule appConfigurationService,
                              ConnectionManagerModule connectionManager) {
        this.appConfigurationService = appConfigurationService;
        this.connectionManager = connectionManager;
    }
    
    @FXML private TextField txtFldBnSecretKey;
    @FXML private TextField txtFldBotPriceCheckTimeout;
    @FXML private TextField txtFldOrderStatusCheckTimeout;
    @FXML private Label helpBotTimeout;
    @FXML private Label helpOrderTimeout;
    @FXML private Label lblPolyNetwork;
    @FXML private Label lblPolyBalance;
    @FXML private Button btnRefreshPolyBalance;
    
    public void initialize() {
        // Создаем модуль и передаем ему все UI компоненты
        module = new SettingsControllerModule(appConfigurationService, connectionManager);
        module.initializeWithUI(
            txtFldBnSecretKey,
            txtFldBotPriceCheckTimeout, txtFldOrderStatusCheckTimeout,
            helpBotTimeout, helpOrderTimeout,
            lblPolyNetwork, lblPolyBalance, btnRefreshPolyBalance
        );
    }
    
    // Все методы FXML просто делегируют к модулю
    @FXML protected void onOkClick() { 
        module.onOkClick(); 
    }
    
    @FXML protected void onCloseClick() { 
        module.onCloseClick(); 
    }

    @FXML protected void onRefreshPolyBalanceClick() {
        module.onRefreshPolyBalanceClick();
    }
}