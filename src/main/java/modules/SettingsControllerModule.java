// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import com.alex.andreiev.bn.gridbot.polymarket.PolymarketEvmAddressNormalizer;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketKeyNormalizer;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.stage.Stage;

import java.util.concurrent.CompletableFuture;

/**
 * Модуль управления контроллером настроек
 * Содержит всю логику инициализации, форматирования и обработки настроек
 */
public class SettingsControllerModule {

    private final AppConfigurationServiceModule appConfigurationService;
    private final ConnectionManagerModule connectionManager;
    private TextField txtFldBnSecretKey;
    private TextField txtFldBotPriceCheckTimeout;
    private TextField txtFldOrderStatusCheckTimeout;
    private Label helpBotTimeout;
    private Label helpOrderTimeout;
    private Label lblPolyNetwork;
    private Label lblPolyBalance;
    private Button btnRefreshPolyBalance;
    
    public SettingsControllerModule(AppConfigurationServiceModule appConfigurationService,
                                    ConnectionManagerModule connectionManager) {
        this.appConfigurationService = appConfigurationService;
        this.connectionManager = connectionManager;
    }
    
    /**
     * Инициализация модуля с привязкой к UI компонентам
     */
    public void initializeWithUI(TextField txtFldBnSecretKey,
                                TextField txtFldBotPriceCheckTimeout,
                                TextField txtFldOrderStatusCheckTimeout,
                                Label helpBotTimeout,
                                Label helpOrderTimeout,
                                Label lblPolyNetwork,
                                Label lblPolyBalance,
                                Button btnRefreshPolyBalance) {
        this.txtFldBnSecretKey = txtFldBnSecretKey;
        if (this.txtFldBnSecretKey != null) {
            this.txtFldBnSecretKey.setTooltip(new Tooltip(
                "Введите seed phrase (12/24 слов). Приложение автоматически получит EVM private key и адрес (m/44'/60'/0'/0/0)."));
        }
        this.txtFldBotPriceCheckTimeout = txtFldBotPriceCheckTimeout;
        this.txtFldOrderStatusCheckTimeout = txtFldOrderStatusCheckTimeout;
        this.helpBotTimeout = helpBotTimeout;
        this.helpOrderTimeout = helpOrderTimeout;
        this.lblPolyNetwork = lblPolyNetwork;
        this.lblPolyBalance = lblPolyBalance;
        this.btnRefreshPolyBalance = btnRefreshPolyBalance;
        
        try {
            setFormatters();
            loadConfiguration();
            setupHelpTooltipsWhenReady();
            applyPolyNetworkStaticLabel();
            refreshPolyBalanceDisplayAsync(false);
        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during Settings controller initialization: " + e.getMessage(), true);
        }
    }

    private void applyPolyNetworkStaticLabel() {
        if (lblPolyNetwork != null) {
            lblPolyNetwork.setText(
                "Polygon mainnet, chain id 137. CLOB: https://clob.polymarket.com — ордера и USDC collateral в этой сети.");
        }
    }

    public void onRefreshPolyBalanceClick() {
        refreshPolyBalanceDisplayAsync(true);
    }

    private void refreshPolyBalanceDisplayAsync(boolean userClicked) {
        if (lblPolyBalance == null) {
            return;
        }
        if (connectionManager == null || !connectionManager.isConnected()
            || connectionManager.getOrderService() == null) {
            lblPolyBalance.setText(
                "USDC: подключитесь к Polymarket на главном экране, затем нажмите «Обновить баланс».");
            return;
        }
        lblPolyBalance.setText("USDC: запрос к CLOB…");
        CompletableFuture.runAsync(() -> {
            try {
                var snap = connectionManager.getOrderService().fetchCollateralBalanceUsdc();
                String line = String.format(
                    "USDC на funder (CLOB COLLATERAL): баланс ≈ %.4f, allowance ≈ %.4f.",
                    snap.balanceUsdc(), snap.allowanceUsdc());
                Platform.runLater(() -> lblPolyBalance.setText(line));
            } catch (Exception e) {
                String prefix = userClicked ? "USDC: ошибка — " : "USDC: не удалось загрузить — ";
                Platform.runLater(() -> lblPolyBalance.setText(prefix + e.getMessage()));
            }
        });
    }
    
    /**
     * Настройка форматтеров для полей ввода
     */
    private void setFormatters() {
        txtFldBotPriceCheckTimeout.setTextFormatter(CommonUtilsModule.getOnlyDigitsTextFormatter());
        txtFldOrderStatusCheckTimeout.setTextFormatter(CommonUtilsModule.getOnlyDigitsTextFormatter());
    }
    
    /**
     * Загрузка конфигурации в поля формы
     */
    private void loadConfiguration() {
        var pk = appConfigurationService.getPolymarketPrivateKey();
        if (pk != null) {
            txtFldBnSecretKey.setText(pk);
        }
        
        var botPriceCheckTimeout = appConfigurationService.getBotPriceCheckTimeout();
        if (botPriceCheckTimeout != null) {
            txtFldBotPriceCheckTimeout.setText(botPriceCheckTimeout.toString());
        }
        
        var orderStatusCheckTimeout = appConfigurationService.getOrderStatusCheckTimeout();
        if (orderStatusCheckTimeout != null) {
            txtFldOrderStatusCheckTimeout.setText(orderStatusCheckTimeout.toString());
        }

        // signature type and funder are auto-managed for mnemonic mode (EOA).
    }
    
    /**
     * Настройка подсказок после готовности сцены
     */
    private void setupHelpTooltipsWhenReady() {
        // Устанавливаем слушатель на изменение сцены
        txtFldBnSecretKey.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                // Когда сцена установлена, настраиваем слушатель на окно
                newScene.windowProperty().addListener((windowObservable, oldWindow, newWindow) -> {
                    if (newWindow instanceof Stage) {
                        Stage parentStage = (Stage) newWindow;
                        // Теперь безопасно настраиваем подсказки
                        HelpTooltipModule.setupBotTimeoutTooltip(helpBotTimeout, parentStage);
                        HelpTooltipModule.setupOrderTimeoutTooltip(helpOrderTimeout, parentStage);
                    }
                });
            }
        });
    }
    
    /**
     * Обработка нажатия кнопки OK
     */
    public void onOkClick() {
        try {
            String prevP = appConfigurationService.getPolymarketPrivateKey();
            int prevSig = appConfigurationService.getPolymarketSignatureType();

            boolean pkDiff;
            try {
                String prevPkNorm = (prevP == null || prevP.isBlank()) ? "" : prevP.trim();
                String next = txtFldBnSecretKey.getText() != null ? txtFldBnSecretKey.getText().trim() : "";
                pkDiff = !next.equals(prevPkNorm);
            } catch (IllegalArgumentException e) {
                pkDiff = true;
            }
            boolean polyChanged = prevSig != 0 || pkDiff;

            String mnemonic = txtFldBnSecretKey.getText() != null ? txtFldBnSecretKey.getText().trim() : "";
            if (mnemonic.isBlank()) {
                throw new IllegalArgumentException("Seed phrase не задана");
            }

            // mnemonic-only mode:
            // - store mnemonic in polymarketPrivateKey field
            // - clear funder (will be derived from mnemonic)
            // - force signature type 0 (EOA)
            appConfigurationService.setPolymarketFunderAddress("");
            appConfigurationService.setPolymarketPrivateKey(txtFldBnSecretKey.getText());
            appConfigurationService.setPolymarketSignatureType(0);
            appConfigurationService.setBotPriceCheckTimeout(Integer.parseInt(txtFldBotPriceCheckTimeout.getText()));
            appConfigurationService.setOrderStatusCheckTimeout(Integer.parseInt(txtFldOrderStatusCheckTimeout.getText()));

            if (connectionManager != null && polyChanged) {
                // Применяем настройки сразу: переподключаемся, чтобы баланс и данные обновились без ручного Connect.
                if (connectionManager.isConnected()) {
                    connectionManager.disconnectFromPolymarket();
                }
                Platform.runLater(() -> {
                    try {
                        connectionManager.handleConnection();
                    } catch (Exception e) {
                        NotificationModule.handleError("Не удалось переподключиться: " + e.getMessage(), true);
                    }
                });
            }
            closeWindow();
        } catch (RuntimeException e) {
            NotificationModule.handleError(e.getMessage(), true);
        }
    }
    
    /**
     * Обработка нажатия кнопки Close
     */
    public void onCloseClick() {
        closeWindow();
    }
    
    /**
     * Закрытие окна настроек
     */
    private void closeWindow() {
        var stage = (Stage) txtFldBnSecretKey.getScene().getWindow();
        stage.close();
    }
}