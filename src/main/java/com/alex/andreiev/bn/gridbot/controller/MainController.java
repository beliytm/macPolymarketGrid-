// 📌 Контроллер теперь только делегирует к модулю - ВСЯ логика перенесена

package com.alex.andreiev.bn.gridbot.controller;



import com.alex.andreiev.bn.gridbot.AccountUiScope;



import modules.MainControllerModule;

import javafx.fxml.FXML;

import javafx.scene.control.*;

import javafx.scene.canvas.Canvas;

import javafx.scene.layout.HBox;

import javafx.scene.input.ContextMenuEvent;

import javafx.scene.input.MouseEvent;

import org.apache.logging.log4j.LogManager;

import org.apache.logging.log4j.Logger;



public class MainController {



    private static final Logger log = LogManager.getLogger(MainController.class);

    private final MainControllerModule module = new MainControllerModule();

    private final String accountDatabasePath;



    /** Для FXML без явного контроллера — основная база. */

    public MainController() {

        this(AccountUiScope.PRIMARY_DATABASE_PATH);

    }



    public MainController(String accountDatabasePath) {

        this.accountDatabasePath = accountDatabasePath != null && !accountDatabasePath.isBlank()

            ? accountDatabasePath

            : AccountUiScope.PRIMARY_DATABASE_PATH;

    }

    

    @FXML private MenuBar menuBar;

    @FXML private Button telegramBtn;

    @FXML private Label lblPolyBalanceMain;

    @FXML private Button btnPolyBalanceHelp;
    @FXML private Button btnPolyBalanceCopy;
    @FXML private Button btnPolyApprove;

    @FXML private MenuItem menuItemConnect;

    @FXML private MenuItem menuItemDisconnect;

    @FXML private MenuItem menuItemCreateBot;

    @FXML private TabPane tabPaneBots;

    @FXML private Button minimizeBtn;

    @FXML private Button maximizeBtn;

    @FXML private Button closeBtn;

    /** Строка под заголовком окна: сюда DualAccountShell помещает переключатель аккаунтов. */
    @FXML private HBox accountSwitcherRow;

    @FXML private Button btnCopyFullLog;

    @FXML private ListView<String> lvStatus;

    @FXML private TableView<modules.ViewModule.GridBotVw> tbvActiveBots;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, Long> tbvActiveBotsBotId;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, String> tbvActiveBotsPair;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, String> tbvActiveBotsRange;

    @FXML private TableView<modules.ViewModule.GridBotVw> tbvDisabledBots;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, Long> tbvDisabledBotsBotId;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, String> tbvDisabledBotsPair;

    @FXML private TableColumn<modules.ViewModule.GridBotVw, String> tbvDisabledBotsRange;

    @FXML private Tab tabActiveBots;

    @FXML private Label lbBotId;

    @FXML private Label lbTradePair;

    @FXML private Label lbPriceRange;

    @FXML private Label lbInvestmentSum;

    @FXML private Label lbGridCount;

    @FXML private Label lbCreationDate;

    @FXML private Label lbDisablingDate;

    @FXML private Canvas canvasGrid;

    @FXML private HBox botBaseInfoHBox;

    @FXML private Label lbTotalProfit;

    @FXML private Label lbGridProfit;

    @FXML private Label lbFloatingProfit;

    @FXML private TableView<modules.ViewModule.OrderVw> tbvOrders;

    @FXML private TableColumn<modules.ViewModule.OrderVw, Long> tbvOrdersId;

    @FXML private TableColumn<modules.ViewModule.OrderVw, String> tbvOrdersSymbol;

    @FXML private TableColumn<modules.ViewModule.OrderVw, String> tbvOrdersPrice;

    @FXML private TableColumn<modules.ViewModule.OrderVw, Double> tbvOrdersOrigQty;

    @FXML private TableColumn<modules.ViewModule.OrderVw, Double> tbvOrdersExecutedQty;

    @FXML private TableColumn<modules.ViewModule.OrderVw, String> tbvOrdersStatus;

    @FXML private TableColumn<modules.ViewModule.OrderVw, String> tbvOrdersSide;

    @FXML private TableColumn<modules.ViewModule.OrderVw, String> tbvOrdersTime;

    @FXML private Tab tabActiveOrders;

    @FXML private Tab tabTrades;

    @FXML private ProgressIndicator progressIndicator;

    @FXML private Pagination tradePagination;

    

    // Новые поля для статистики

    @FXML private Tab tabStatistic;

    @FXML private TableView<modules.ViewModule.StatisticVw> tbvStatistic;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, Long> tbvStatisticBotId;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticTradePairs;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticPriceRange;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticInvestmentSum;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, Integer> tbvStatisticGridCount;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticCreateDate;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticResetDate;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticTotalProfit;

    @FXML private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticGridProfit;



    public void initialize() {

        module.initializeWithUI(

            menuBar, menuItemConnect, menuItemDisconnect, menuItemCreateBot,

            tabPaneBots, minimizeBtn, maximizeBtn, closeBtn, btnCopyFullLog, lvStatus,

            tbvActiveBots, tbvActiveBotsBotId, tbvActiveBotsPair, tbvActiveBotsRange,

            tbvDisabledBots, tbvDisabledBotsBotId, tbvDisabledBotsPair, tbvDisabledBotsRange,

            tabActiveBots, lbBotId, lbTradePair, lbPriceRange, lbInvestmentSum,

            lbGridCount, lbCreationDate, lbDisablingDate, canvasGrid, botBaseInfoHBox,

            lbTotalProfit, lbGridProfit, lbFloatingProfit, tbvOrders, tbvOrdersId,

            tbvOrdersSymbol, tbvOrdersPrice, tbvOrdersOrigQty, tbvOrdersExecutedQty,

            tbvOrdersStatus, tbvOrdersSide, tbvOrdersTime, tabActiveOrders, tabTrades,

            progressIndicator, tradePagination, tabStatistic, tbvStatistic,

            tbvStatisticBotId, tbvStatisticTradePairs, tbvStatisticPriceRange,

            tbvStatisticInvestmentSum, tbvStatisticGridCount, tbvStatisticCreateDate,

            tbvStatisticResetDate, tbvStatisticTotalProfit, tbvStatisticGridProfit,

            lblPolyBalanceMain,
            accountDatabasePath

        );



        setupTelegramButtonHover();

    }



    private void setupTelegramButtonHover() {

        final String normalStyle =

            "-fx-background-color: transparent;" +

            "-fx-text-fill: white;" +

            "-fx-cursor: hand;" +

            "-fx-padding: 6 10 6 10;" +

            "-fx-background-radius: 0;" +

            "-fx-border-radius: 0;" +

            "-fx-border-width: 0;" +

            "-fx-background-insets: 0;";

        final String hoverStyle =

            "-fx-background-color: #1BB394;" +

            "-fx-text-fill: white;" +

            "-fx-cursor: hand;" +

            "-fx-padding: 6 10 6 10;" +

            "-fx-background-radius: 0;" +

            "-fx-border-radius: 0;" +

            "-fx-border-width: 0;" +

            "-fx-background-insets: 0;";



        telegramBtn.setStyle(normalStyle);

        log.info("[TelegramBtn] Initial style applied: {}", normalStyle);

        log.info("[TelegramBtn] Button ID: {}, Parent: {}", telegramBtn.getId(), telegramBtn.getParent());



        telegramBtn.setOnMouseEntered(e -> {

            telegramBtn.setStyle(hoverStyle);

            log.info("[TelegramBtn] HOVER ON — style: {}", hoverStyle);

        });



        telegramBtn.setOnMouseExited(e -> {

            telegramBtn.setStyle(normalStyle);

            log.info("[TelegramBtn] HOVER OFF — style: {}", normalStyle);

        });



        log.info("[TelegramBtn] Hover handlers registered successfully");

    }



    // Все методы FXML просто делегируют к модулю

    @FXML protected void onConnectClick() { module.onConnectClick(); }

    @FXML protected void onExitClick() { module.onExitClick(); }

    @FXML protected void onSettingsClick() { module.onSettingsClick(); }

    @FXML protected void onCreateBotClick() { module.onCreateBotClick(); }

    @FXML protected void onChangeActiveBot() { module.onChangeActiveBot(); }

    @FXML protected void onDisconnectClick() { module.onDisconnectClick(); }

    @FXML protected void onActiveBotContextMenuRequested(ContextMenuEvent event) { module.onActiveBotContextMenuRequested(event); }

    @FXML protected void onDisabledBotContextMenuRequested(ContextMenuEvent event) { module.onDisabledBotContextMenuRequested(event); }

    @FXML protected void onActiveBotStop() { module.onActiveBotStop(); }

    @FXML protected void onStoppedBotDelete() { module.onStoppedBotDelete(); }

    @FXML public void handleMinimize() { module.handleMinimize(); }

    @FXML public void handleMaximize() { module.handleMaximize(); }

    @FXML public void handleClose() { module.handleClose(); }

    @FXML private void showFileMenu(MouseEvent event) { module.showFileMenu(event); }

    @FXML private void showHelpMenu(MouseEvent event) { module.showHelpMenu(event); }

    @FXML private void onTelegramClick() { module.onTelegramClick(); }

    @FXML private void onPolyBalanceHelpClick() { module.onPolyBalanceHelpClick(); }

    @FXML private void onPolyBalanceCopyClick() { module.onPolyBalanceCopyClick(); }

    @FXML private void onPolyApproveClick() { module.onPolyApproveClick(); }





    public void cleanupResources() { module.cleanupResources(); }

    public HBox getAccountSwitcherRow() {
        return accountSwitcherRow;
    }

}

