//src/main/java/com/alex/andreiev/bn/gridbot/controller/MainControllerModule.java
// 📌 Этот модуль реализован по полной модульной архитектуре
package modules;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.scene.layout.Priority;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;

import modules.GridPreviewServiceModule;
import modules.MenuActionsModule;
import javafx.scene.control.Tab;
import modules.ModelDbModule.GridBotDb;
import modules.ModelDbModule.OrderDb;
import modules.StylesModule;
import modules.TableConfigurationModule;
import java.util.HashSet;

import org.mapstruct.factory.Mappers;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.collections.FXCollections;
import modules.BotManagementModule;
import modules.ChangeBotModule;
import modules.ModelMapperModule;
import modules.SymbolModule.Symbol;
import modules.TradeModule.OrderSide;
import modules.TradeModule.OrderType;
import modules.ModelDbModule.GridProfitPair;
import modules.ViewModule.GridBotVw;
import modules.ViewModule.OrderVw;
import modules.NotificationModule;
import modules.NotificationSubscriptionModule;
import modules.BindingUtilsModule;
import modules.CommonUtilsModule;
import modules.ComponentUtilsModule;
import modules.ConnectionManagerModule;
import com.alex.andreiev.bn.gridbot.AccountUiScope;
import com.alex.andreiev.bn.gridbot.core.Utils;

import static modules.MathUtilsModule.getDecimal;

import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Pagination;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Label;
import javafx.scene.control.ButtonType;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextField;
import javafx.scene.control.ButtonBar;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.Scene;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import java.util.HashMap;
import javafx.scene.input.MouseButton;
import java.util.Map;
import java.util.Set;
import java.math.BigDecimal;

@Log4j2
public class MainControllerModule {

    private MenuBar menuBar;
    private MenuItem menuItemConnect;
    private MenuItem menuItemDisconnect;
    private MenuItem menuItemCreateBot;
    private TabPane tabPaneBots;
    private Button minimizeBtn;
    private Button maximizeBtn;
    private Button closeBtn;
    private Button btnCopyFullLog;
    private ListView<String> lvStatus;
    private TableView<GridBotVw> tbvActiveBots;
    private TableColumn<GridBotVw, Long> tbvActiveBotsBotId;
    private TableColumn<GridBotVw, String> tbvActiveBotsPair;
    private TableColumn<GridBotVw, String> tbvActiveBotsRange;
    private TableView<GridBotVw> tbvDisabledBots;
    private TableColumn<GridBotVw, Long> tbvDisabledBotsBotId;
    private TableColumn<GridBotVw, String> tbvDisabledBotsPair;
    private TableColumn<GridBotVw, String> tbvDisabledBotsRange;
    private Tab tabActiveBots;
    private Label lbBotId;
    private Label lbTradePair;
    private Label lbPriceRange;
    private Label lbInvestmentSum;
    private Label lbGridCount;
    private Label lbCreationDate;
    private Label lbDisablingDate;
    private Canvas canvasGrid;
    private HBox botBaseInfoHBox;
    private Label lbTotalProfit;
    private Label lbGridProfit;
    private Label lbFloatingProfit;
    private TableView<OrderVw> tbvOrders;
    private TableColumn<OrderVw, Long> tbvOrdersId;
    private TableColumn<OrderVw, String> tbvOrdersSymbol;
    private TableColumn<OrderVw, String> tbvOrdersPrice;
    private TableColumn<OrderVw, Double> tbvOrdersOrigQty;
    private TableColumn<OrderVw, Double> tbvOrdersExecutedQty;
    private TableColumn<OrderVw, String> tbvOrdersStatus;
    private TableColumn<OrderVw, String> tbvOrdersSide;
    private TableColumn<OrderVw, String> tbvOrdersTime;
    private Tab tabActiveOrders;
    private Tab tabTrades;
    private ProgressIndicator progressIndicator;
    private Pagination tradePagination;
    private Label lblPolyBalanceMain;

    private final ModelMapperModule ModelMapperModule = Mappers.getMapper(ModelMapperModule.class);
    private ObservableList<GridBotVw> activeBotList;
    private ObservableList<GridBotVw> disabledBotList;

    private boolean resourcesCleanedUp;

    private final BooleanProperty isConnected = new SimpleBooleanProperty(false);
    private final SimpleObjectProperty<GridBotVw> selectedBot = new SimpleObjectProperty<>();
    private Symbol currentSymbol;
    private Disposable subscribeOnOrderEventsDescriptor;
    private Disposable subscribeOnTradeEventsDescriptor;
    private final ObservableList<OrderVw> currentOrders = FXCollections.observableArrayList();
    private final SimpleBooleanProperty tradeChangeEvent = new SimpleBooleanProperty();

    private List<GridProfitPair> currentGridTotals = new ArrayList<>();
    private ContextMenu lastOpenedContextMenu;
    private Consumer<GridPreviewServiceModule.GridPreviewData> gridPreviewListener;
    private ConnectionManagerModule connectionManager;
    private String accountDatabasePath = "db/.db";
    private BotManagementModule botManagementModule;
    private Map<Integer, GridLevelModule> levelIndexMap = new HashMap<>();
    private Map<Integer, Double> buttonYPositions = new HashMap<>();
    private Set<Double> manualSellOrders = new HashSet<>();

    private Tab tabStatistic;
    private TableView<modules.ViewModule.StatisticVw> tbvStatistic;
    private TableColumn<modules.ViewModule.StatisticVw, Long> tbvStatisticBotId;
    private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticTradePairs;
    private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticPriceRange;
    private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticInvestmentSum;
    private TableColumn<modules.ViewModule.StatisticVw, Integer> tbvStatisticGridCount;
    private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticCreateDate;
    private TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticResetDate;
    private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticTotalProfit;
    private TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticGridProfit;
    private ObservableList<modules.ViewModule.StatisticVw> statisticList;
    private StatisticModule statisticModule;

    public void initializeWithUI(MenuBar menuBar, MenuItem menuItemConnect, MenuItem menuItemDisconnect, 
                                MenuItem menuItemCreateBot, TabPane tabPaneBots, Button minimizeBtn, 
                                Button maximizeBtn, Button closeBtn, Button btnCopyFullLog, ListView<String> lvStatus,
                                TableView<GridBotVw> tbvActiveBots, TableColumn<GridBotVw, Long> tbvActiveBotsBotId,
                                TableColumn<GridBotVw, String> tbvActiveBotsPair, TableColumn<GridBotVw, String> tbvActiveBotsRange,
                                TableView<GridBotVw> tbvDisabledBots, TableColumn<GridBotVw, Long> tbvDisabledBotsBotId,
                                TableColumn<GridBotVw, String> tbvDisabledBotsPair, TableColumn<GridBotVw, String> tbvDisabledBotsRange,
                                Tab tabActiveBots, Label lbBotId, Label lbTradePair, Label lbPriceRange, 
                                Label lbInvestmentSum, Label lbGridCount, Label lbCreationDate, Label lbDisablingDate, 
                                Canvas canvasGrid, HBox botBaseInfoHBox, Label lbTotalProfit, Label lbGridProfit, 
                                Label lbFloatingProfit, TableView<OrderVw> tbvOrders, TableColumn<OrderVw, Long> tbvOrdersId,
                                TableColumn<OrderVw, String> tbvOrdersSymbol, TableColumn<OrderVw, String> tbvOrdersPrice,
                                TableColumn<OrderVw, Double> tbvOrdersOrigQty, TableColumn<OrderVw, Double> tbvOrdersExecutedQty,
                                TableColumn<OrderVw, String> tbvOrdersStatus, TableColumn<OrderVw, String> tbvOrdersSide,
                                TableColumn<OrderVw, String> tbvOrdersTime, Tab tabActiveOrders, Tab tabTrades, 
                                ProgressIndicator progressIndicator, Pagination tradePagination,
                                Tab tabStatistic, TableView<modules.ViewModule.StatisticVw> tbvStatistic,
                                TableColumn<modules.ViewModule.StatisticVw, Long> tbvStatisticBotId,
                                TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticTradePairs,
                                TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticPriceRange,
                                TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticInvestmentSum,
                                TableColumn<modules.ViewModule.StatisticVw, Integer> tbvStatisticGridCount,
                                TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticCreateDate,
                                TableColumn<modules.ViewModule.StatisticVw, String> tbvStatisticResetDate,
                                TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticTotalProfit,
                                TableColumn<modules.ViewModule.StatisticVw, Double> tbvStatisticGridProfit,
                                Label lblPolyBalanceMain,
                                String accountDatabasePath) {
        
        // Сохраняем все существующие поля
        this.menuBar = menuBar;
        this.menuItemConnect = menuItemConnect;
        this.menuItemDisconnect = menuItemDisconnect;
        this.menuItemCreateBot = menuItemCreateBot;
        this.tabPaneBots = tabPaneBots;
        this.minimizeBtn = minimizeBtn;
        this.maximizeBtn = maximizeBtn;
        this.closeBtn = closeBtn;
        this.btnCopyFullLog = btnCopyFullLog;
        this.lvStatus = lvStatus;
        this.tbvActiveBots = tbvActiveBots;
        this.tbvActiveBotsBotId = tbvActiveBotsBotId;
        this.tbvActiveBotsPair = tbvActiveBotsPair;
        this.tbvActiveBotsRange = tbvActiveBotsRange;
        this.tbvDisabledBots = tbvDisabledBots;
        this.tbvDisabledBotsBotId = tbvDisabledBotsBotId;
        this.tbvDisabledBotsPair = tbvDisabledBotsPair;
        this.tbvDisabledBotsRange = tbvDisabledBotsRange;
        this.tabActiveBots = tabActiveBots;
        this.lbBotId = lbBotId;
        this.lbTradePair = lbTradePair;
        this.lbPriceRange = lbPriceRange;
        this.lbInvestmentSum = lbInvestmentSum;
        this.lbGridCount = lbGridCount;
        this.lbCreationDate = lbCreationDate;
        this.lbDisablingDate = lbDisablingDate;
        this.canvasGrid = canvasGrid;
        this.botBaseInfoHBox = botBaseInfoHBox;
        this.lbTotalProfit = lbTotalProfit;
        this.lbGridProfit = lbGridProfit;
        this.lbFloatingProfit = lbFloatingProfit;
        this.tbvOrders = tbvOrders;
        this.tbvOrdersId = tbvOrdersId;
        this.tbvOrdersSymbol = tbvOrdersSymbol;
        this.tbvOrdersPrice = tbvOrdersPrice;
        this.tbvOrdersOrigQty = tbvOrdersOrigQty;
        this.tbvOrdersExecutedQty = tbvOrdersExecutedQty;
        this.tbvOrdersStatus = tbvOrdersStatus;
        this.tbvOrdersSide = tbvOrdersSide;
        this.tbvOrdersTime = tbvOrdersTime;
        this.tabActiveOrders = tabActiveOrders;
        this.tabTrades = tabTrades;
        this.progressIndicator = progressIndicator;
        this.tradePagination = tradePagination;
        this.lblPolyBalanceMain = lblPolyBalanceMain;
        
        // Добавляем новые поля статистики
        this.tabStatistic = tabStatistic;
        this.tbvStatistic = tbvStatistic;
        this.tbvStatisticBotId = tbvStatisticBotId;
        this.tbvStatisticTradePairs = tbvStatisticTradePairs;
        this.tbvStatisticPriceRange = tbvStatisticPriceRange;
        this.tbvStatisticInvestmentSum = tbvStatisticInvestmentSum;
        this.tbvStatisticGridCount = tbvStatisticGridCount;
        this.tbvStatisticCreateDate = tbvStatisticCreateDate;
        this.tbvStatisticResetDate = tbvStatisticResetDate;
        this.tbvStatisticTotalProfit = tbvStatisticTotalProfit;
        this.tbvStatisticGridProfit = tbvStatisticGridProfit;
        this.accountDatabasePath = (accountDatabasePath != null && !accountDatabasePath.isBlank())
            ? accountDatabasePath
            : "db/.db";

        initialize();
    }

    private void setPolyBalanceText(String text) {
        if (lblPolyBalanceMain == null) {
            return;
        }
        Platform.runLater(() -> lblPolyBalanceMain.setText(text != null ? text : "PUSD: —"));
    }

    private void refreshPolyBalanceFromConnectionSnapshot() {
        if (connectionManager == null || !connectionManager.isConnected()) {
            setPolyBalanceText("PUSD: —");
            return;
        }
        Double onChainBal = connectionManager.getLastCollateralWalletBalance();
        Double onChainAllow = connectionManager.getLastCollateralWalletAllowanceToExchangeV2();
        String onChainAllowRaw = connectionManager.getLastCollateralWalletAllowanceRawToExchangeV2();
        if (onChainBal != null && onChainAllow != null) {
            String allowText = (onChainAllowRaw != null && onChainAllowRaw.trim().length() >= 40)
                ? "MAX"
                : String.format(java.util.Locale.US, "%.4f", onChainAllow);
            setPolyBalanceText(String.format(java.util.Locale.US, "PUSD: %.4f (allowance %s)", onChainBal, allowText));
            return;
        }
        // fallback: CLOB snapshot (может быть 0 даже при наличии средств on-chain)
        var snap = connectionManager.getLastCollateralBalanceUsdc();
        if (snap != null) {
            setPolyBalanceText(String.format("PUSD: %.4f (CLOB allowance %.4f)", snap.balanceUsdc(), snap.allowanceUsdc()));
        } else {
            setPolyBalanceText("PUSD: загрузка…");
        }
    }

    public void initialize() {
        try {
            tabPaneBots.getStyleClass().add(TabPane.STYLE_CLASS_FLOATING);
            tabActiveBots.getStyleClass().add(TabPane.STYLE_CLASS_FLOATING);
            tabActiveOrders.getStyleClass().add(TabPane.STYLE_CLASS_FLOATING);
            tabTrades.getStyleClass().add(TabPane.STYLE_CLASS_FLOATING);
            tabStatistic.getStyleClass().add(TabPane.STYLE_CLASS_FLOATING);
        
            menuBar.sceneProperty().addListener((observable, oldScene, newScene) -> {
                if (newScene != null) {
                    StylesModule.applyGlobalStyles(newScene);
                    newScene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
                        if (lastOpenedContextMenu != null) {
                            lastOpenedContextMenu.hide();
                        }
                    });
                    Platform.runLater(() -> logUiLayoutSnapshot("scene_attached"));
                }
            });
        
            initBaseServices();
            NotificationSubscriptionModule.setupNotificationSubscription(lvStatus);
            if (btnCopyFullLog != null) {
                btnCopyFullLog.setOnAction(e ->
                    NotificationSubscriptionModule.copyEntireStatusLogToClipboard(lvStatus));
            }
            initComponents();
            setPolyBalanceText("PUSD: —");
            setupGridPreviewListener();
            setupBotManagementCallbacks();
            WindowControlsModule.setupWindowControlStyles(minimizeBtn, maximizeBtn, closeBtn);
            
            tbvActiveBots.setOnMousePressed(e -> {
                if (lastOpenedContextMenu != null && e.getButton() == MouseButton.PRIMARY) {
                    lastOpenedContextMenu.hide();
                }
            });
            
            tbvDisabledBots.setOnMousePressed(e -> {
                if (lastOpenedContextMenu != null && e.getButton() == MouseButton.PRIMARY) {
                    lastOpenedContextMenu.hide();
                }
            });

            Tab spacerTab = new Tab();
            spacerTab.setDisable(true);
            spacerTab.setStyle("-fx-max-width: 20; -fx-background-color: transparent; -fx-opacity: 0;");
            spacerTab.setGraphic(null);
            spacerTab.setText("");

            tabPaneBots.getTabs().add(1, spacerTab);

            // Автоподключение: второй аккаунт позже, чтобы не конкурировать с первым за Node bridge / CLOB
            long delayMs = AccountUiScope.SECONDARY_DATABASE_PATH.equals(accountDatabasePath) ? 2200L : 500L;
            Platform.runLater(() -> {
                try {
                    Thread.sleep(delayMs);
                    attemptAutoConnection();
                } catch (InterruptedException e) {
                    Utils.logWarning("Задержка автоподключения прервана");
                }
            });
            
        } catch (RuntimeException e) {
            NotificationModule.handleError("Error during Main Controller initialization: " + e.getMessage(), true);
        }
    }

    private void logUiLayoutSnapshot(String phase) {
        try {
            var sc = menuBar != null ? menuBar.getScene() : null;
            log.info(
                "[MainController UI] phase={} db={} scene={} sceneWxH={}x{} tbvActiveBots items={} w={} lvStatus w={} h={} items={}",
                phase,
                accountDatabasePath,
                sc != null,
                sc != null ? sc.getWidth() : -1,
                sc != null ? sc.getHeight() : -1,
                tbvActiveBots != null && tbvActiveBots.getItems() != null ? tbvActiveBots.getItems().size() : -1,
                tbvActiveBots != null ? tbvActiveBots.getWidth() : -1,
                lvStatus != null ? lvStatus.getWidth() : -1,
                lvStatus != null ? lvStatus.getHeight() : -1,
                lvStatus != null && lvStatus.getItems() != null ? lvStatus.getItems().size() : -1);
        } catch (Exception e) {
            log.warn("[MainController UI] layout snapshot failed: {}", e.getMessage());
        }
    }

    private void setupGridPreviewListener() {
        gridPreviewListener = previewData -> {
            Platform.runLater(() -> {
                if (selectedBot.get() == null) {
                    ComponentUtilsModule.drawBotGridWithLevels(canvasGrid, previewData.levels, 
                        previewData.precision, previewData.zoomFactor);
                }
            });
        };
        GridPreviewServiceModule.addListener(gridPreviewListener);
    }

    private void setupBotManagementCallbacks() {
        try {
            botManagementModule = new BotManagementModule();
            botManagementModule.initialize();
            botManagementModule.setConnectionManager(connectionManager);
            
            botManagementModule.setOnBotStoppedCallback(stoppedBot -> {
                activeBotList.removeIf(bot -> bot.getId().equals(stoppedBot.getId()));
                disabledBotList.add(stoppedBot);
            });
            
            botManagementModule.setOnBotDeletedCallback(deletedBot -> {
                disabledBotList.removeIf(bot -> bot.getId().equals(deletedBot.getId()));
            });
            
            botManagementModule.setOnBotChangedCallback(changedBot -> {
                var worker = connectionManager.getGridBotService().getBotWorker(changedBot.getId());
                if (worker != null) {
                    worker.setInvestmentSum(changedBot.getInvestmentSum());
                }
                
                Platform.runLater(() -> {
                    var currentSelection = tbvActiveBots.getSelectionModel().getSelectedItem();
                    tbvActiveBots.getSelectionModel().clearSelection();
                    tbvActiveBots.getSelectionModel().select(currentSelection);
                    displayBotInfo(changedBot);
                });
            });
            
            // Инициализируем модуль статистики
            initializeStatisticModule();
            
        } catch (Exception e) {
            NotificationModule.handleError("Error initializing bot management module: " + e.getMessage(), true);
        }
    }

    private void initBaseServices() {
        try {
            connectionManager = new ConnectionManagerModule(accountDatabasePath);
            connectionManager.initialize();
            log.info("[MainController] ConnectionManager ready db={} connected={}",
                accountDatabasePath, connectionManager.isConnected());

            connectionManager.setProgressCallback(visible -> progressIndicator.setVisible(visible));
            connectionManager.setConnectionResultCallback(success -> {
                            isConnected.setValue(success);
                            if (success) {
                                try {
                                    refreshPolyBalanceFromConnectionSnapshot();
                                    activeBotList = FXCollections.observableArrayList(
                                        connectionManager.getGridBotService().getActiveBots().stream()
                                            .map(ModelMapperModule::convertGridBotDbToGridBotView).toList());
                                    tbvActiveBots.setItems(activeBotList);
                                    
                                    disabledBotList = FXCollections.observableArrayList(
                                        connectionManager.getGridBotService().getDisabledBots().stream()
                                            .map(ModelMapperModule::convertGridBotDbToGridBotView).toList());
                                    tbvDisabledBots.setItems(disabledBotList);
                                    
                                    this.subscribeOnOrderEventsDescriptor = subscribeOnOrderEvents();
                                    this.subscribeOnTradeEventsDescriptor = subscribeOnTradeEvents();

                                    log.info("[MainController] Polymarket connect OK db={} activeBots={} disabledBots={}",
                                        accountDatabasePath,
                                        activeBotList.size(),
                                        disabledBotList.size());
                                    Platform.runLater(() -> logUiLayoutSnapshot("after_connect_load_bots"));
                                    
                                    NotificationModule.handleInfo("Connected and data loaded successfully");
                                    
                                } catch (RuntimeException e) {
                                    NotificationModule.handleError("Error loading data after connection: " + e.getMessage(), true);
                                    connectionManager.disconnectFromPolymarket();
                                    setPolyBalanceText("USDC: —");
                                }
                            } else {
                                setPolyBalanceText("USDC: —");
                            }
                        });
        } catch (Exception e) {
            NotificationModule.handleError("Error initializing connection manager: " + e.getMessage(), true);
        }
    }

    /**
     * Попытка автоматического подключения при запуске
     */
    public void attemptAutoConnection() {
        if (connectionManager != null && !connectionManager.isConnected()) {
            log.info("[MainController] attemptAutoConnect db={}", accountDatabasePath);
            Utils.log("Попытка автоматического подключения при запуске...");
            connectionManager.tryAutoConnect();
        }
    }

    private void initComponents() {
        tabPaneBots.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            var botVw = (newTab.equals(tabActiveBots) ? tbvActiveBots : tbvDisabledBots)
                .getSelectionModel().getSelectedItem();
            displayBotInfo(botVw);
        });
        
        botBaseInfoHBox.heightProperty().addListener((observable, oldValue, newValue) -> {
            canvasGrid.setHeight(newValue.doubleValue() - 5);
            var bot = selectedBot.get();
            if (bot != null) {
                try {
                    var filledUnParentedOrders = connectionManager.getOrderService().findUnParentedFilledBuyOrdersByBotId(bot.getId()).stream()
                        .map(OrderDb::getGridPrice)
                        .collect(Collectors.toSet());

                    var levels = connectionManager.getGridBotService().getGridLevelsForBot(bot.getId());
                    if (currentSymbol != null) {
                        modules.GridChartModule.drawGridWithProfitInfo(canvasGrid, levels,
                            currentSymbol.getQuoteAssetPrecision(), filledUnParentedOrders, currentGridTotals, manualSellOrders);
                    }
                } catch (InterruptedException e) {
                    throw new RuntimeException(e.getMessage(), e);
                }
            }
        });

        TableConfigurationModule.configureBotTables(
            tbvActiveBots, tbvActiveBotsBotId, tbvActiveBotsPair, tbvActiveBotsRange,
            tbvDisabledBots, tbvDisabledBotsBotId, tbvDisabledBotsPair, tbvDisabledBotsRange,
            this::botSelectionChangedHandler);
        TableConfigurationModule.configureOrdersTable(
            tbvOrders, tbvOrdersId, tbvOrdersSymbol, tbvOrdersPrice, tbvOrdersOrigQty,
            tbvOrdersExecutedQty, tbvOrdersStatus, tbvOrdersSide, tbvOrdersTime, currentOrders);

        menuItemConnect.disableProperty().bind(isConnected);
        menuItemCreateBot.disableProperty().bind(isConnected.not());
        menuItemDisconnect.disableProperty().bind(isConnected.not());
        bindBotDetailsFields();
        modules.GridChartModule.cleanCanvas(canvasGrid);

        canvasGrid.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                handleButtonClick(event.getY());
            }
        });
        
        progressIndicator.setStyle(
            "-fx-progress-color: #1BB394; " +
            "-fx-accent: #1BB394;"
        );
    }

    public void onConnectClick() {
        setPolyBalanceText("PUSD: подключение…");
        connectionManager.handleConnection();
    }

    public void onExitClick() {
        cleanupResources();
        Platform.exit();
    }

    public void onSettingsClick() {
        modules.SettingsDialogModule.showSettingsDialog(
            connectionManager.getAppConfigurationService(), connectionManager);
    }

    public void onTelegramClick() {
        modules.TelegramModule.openTelegramWindow(connectionManager.getAppConfigurationService());
    }

    public void onPolyBalanceCopyClick() {
        String addr = connectionManager != null ? connectionManager.getLastFunderAddressUsed() : null;
        if (addr == null || addr.isBlank()) {
            NotificationModule.handleWarning("Нет адреса funder для копирования (сначала подключитесь).", false);
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(addr);
        Clipboard.getSystemClipboard().setContent(content);
        NotificationModule.handleInfo("Funder address скопирован: " + addr);
    }

    public void onPolyApproveClick() {
        if (connectionManager == null || !connectionManager.isConnected()) {
            NotificationModule.handleWarning("Сначала подключитесь к Polymarket (Connect).", true);
            return;
        }
        var dialog = ComponentUtilsModule.getConfirmationDialog(
            "Сделать approve collateral token (PUSD) для ExchangeV2?\n\n"
                + "Это нужно один раз, чтобы CLOB мог использовать PUSD для ордеров.\n"
                + "Будет выставлен максимальный allowance (max uint256).");
        if (dialog.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) != javafx.scene.control.ButtonType.OK) {
            return;
        }
        connectionManager.approveCollateralMaxAsync()
            .thenAccept(ok -> {
                if (ok) {
                    Platform.runLater(this::refreshPolyBalanceFromConnectionSnapshot);
                }
            });
    }

    public void onPolyBalanceHelpClick() {
        Platform.runLater(() -> {
            // Упрощённый режим: показываем только адрес для пополнения (EOA из seed phrase).
            String depositAddr = connectionManager != null ? connectionManager.getLastSignerAddress() : null;
            Double walletBal = connectionManager != null ? connectionManager.getLastCollateralWalletBalance() : null;

            // Окно как в Create bot: кастомный titlebar + темная тема, компактный размер "по контенту".
            Stage stage = new Stage();
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setResizable(false);
            stage.initModality(Modality.APPLICATION_MODAL);

            HBox titleBar = new HBox();
            titleBar.setStyle("-fx-background-color: #121212; -fx-padding: 5 10 5 10;");
            titleBar.setPrefHeight(30);
            titleBar.setAlignment(Pos.CENTER_LEFT);

            Label titleLabel = new Label("Polymarket balance");
            titleLabel.setTextFill(javafx.scene.paint.Color.web("#1BB394"));
            titleLabel.setStyle("-fx-font-family: 'Inter'; -fx-font-weight: normal;");

            javafx.scene.control.Button closeButton = new javafx.scene.control.Button("✕");
            closeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");
            closeButton.setOnAction(e -> stage.close());

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            titleBar.getChildren().addAll(titleLabel, spacer, closeButton);

            VBox content = new VBox(10);
            content.setPadding(new Insets(12));
            content.setStyle("-fx-background-color: #121212;");

            Label info = new Label(
                "1) Отправьте PUSD (Polygon) на адрес ниже.\n"
                    + "2) Нажмите Connect.\n"
                    + "3) Если попросит — нажмите Approve один раз.\n");
            info.setWrapText(true);
            info.setStyle("-fx-text-fill: white;");
            info.setMaxWidth(520);

            HBox depositRow = new HBox(8);
            depositRow.setAlignment(Pos.CENTER_LEFT);
            Label depositLabel = new Label("Адрес для пополнения (Polygon, PUSD):");
            depositLabel.setStyle("-fx-text-fill: white;");
            TextField depositField = new TextField(depositAddr == null ? "" : depositAddr);
            depositField.setEditable(false);
            depositField.setPrefWidth(420);
            depositField.setStyle(
                "-fx-background-color: #121212; -fx-text-fill: white; -fx-border-color: #444444; -fx-border-width: 1;"
                    + " -fx-border-radius: 7; -fx-background-radius: 7;");
            javafx.scene.control.Button depositCopy = new javafx.scene.control.Button("⧉");
            depositCopy.setStyle("-fx-background-color: transparent; -fx-text-fill: #1BB394; -fx-cursor: hand;");
            depositCopy.setOnAction(e -> {
                if (depositAddr == null || depositAddr.isBlank()) {
                    NotificationModule.handleWarning("Адрес не получен (сначала подключитесь).", false);
                    return;
                }
                ClipboardContent clip = new ClipboardContent();
                clip.putString(depositAddr);
                Clipboard.getSystemClipboard().setContent(clip);
                NotificationModule.handleInfo("Адрес скопирован");
            });
            depositRow.getChildren().addAll(depositLabel, depositField, depositCopy);

            Label walletLine = new Label(walletBal == null
                ? "Баланс PUSD: (не загружено)"
                : String.format(java.util.Locale.US, "Баланс PUSD: ≈ %.4f", walletBal));
            walletLine.setWrapText(true);
            walletLine.setStyle("-fx-text-fill: white;");

            content.getChildren().addAll(info, depositRow, walletLine);

            VBox root = new VBox();
            root.setStyle("-fx-background-color: #121212; -fx-border-color: white; -fx-border-width: 1;");
            root.getChildren().addAll(titleBar, content);

            Scene scene = new Scene(root);
            stage.setScene(scene);

            // Перетаскивание как в Create bot
            final double[] dragDelta = new double[2];
            titleBar.setOnMousePressed(me -> {
                dragDelta[0] = stage.getX() - me.getScreenX();
                dragDelta[1] = stage.getY() - me.getScreenY();
            });
            titleBar.setOnMouseDragged(me -> {
                stage.setX(me.getScreenX() + dragDelta[0]);
                stage.setY(me.getScreenY() + dragDelta[1]);
            });

            stage.sizeToScene();
            stage.showAndWait();
        });
    }

    public void onCreateBotClick() {
        modules.BotCreationDialogModule.showCreateBotDialog(connectionManager, createdBot -> {
            var botVw = ModelMapperModule.convertGridBotDbToGridBotView(createdBot);
            activeBotList.add(botVw);
        });
    }

    public void onChangeActiveBot() {
        var selectedBot = tbvActiveBots.getSelectionModel().getSelectedItem();
        if (selectedBot != null && currentSymbol != null) {
            ChangeBotModule.showChangeBotDialog(selectedBot, currentSymbol, 
                connectionManager.getGridBotService(), this::handleBotChanged);
        }
    }

    private void handleBotChanged(GridBotVw changedBot) {
        var worker = connectionManager.getGridBotService().getBotWorker(changedBot.getId());
        if (worker != null) {
            worker.setInvestmentSum(changedBot.getInvestmentSum());
        }
        Platform.runLater(() -> {
            tbvActiveBots.refresh();
            displayBotInfo(changedBot);
        });
    }

    public void onDisconnectClick() {
        connectionManager.disconnectFromPolymarket();
        isConnected.setValue(false);
        setPolyBalanceText("PUSD: —");
        NotificationModule.handleInfo("Disconnected");
    }

    public void onActiveBotContextMenuRequested(ContextMenuEvent event) {
        var selectedBot = tbvActiveBots.getSelectionModel().getSelectedItem();
        if (selectedBot != null) {
            if (lastOpenedContextMenu != null) {
                lastOpenedContextMenu.hide();
            }
            
            ContextMenu contextMenu = new ContextMenu();
            contextMenu.setStyle("-fx-background-color: black;");
            
            MenuItem stopItem = new MenuItem("Stop Bot");
            stopItem.setStyle("-fx-text-fill: white;");
            stopItem.setOnAction(e -> onActiveBotStop());
            
            MenuItem changeItem = new MenuItem("Change Bot");
            changeItem.setStyle("-fx-text-fill: white;");
            changeItem.setOnAction(e -> onChangeActiveBot());
            
            MenuItem resetStatsItem = new MenuItem("Reset Statistics");
            resetStatsItem.setStyle("-fx-text-fill: white;");
            resetStatsItem.setOnAction(e -> onResetBotStatistics());
            
            contextMenu.getItems().addAll(stopItem, changeItem, resetStatsItem);
            lastOpenedContextMenu = contextMenu;
            
            contextMenu.setOnHidden(e -> {
                if (lastOpenedContextMenu == contextMenu) {
                    lastOpenedContextMenu = null;
                }
            });
            
            tbvActiveBots.setOnMousePressed(e -> {
                if (lastOpenedContextMenu != null) {
                    lastOpenedContextMenu.hide();
                }
            });
            
            contextMenu.show(tbvActiveBots, event.getScreenX(), event.getScreenY());
        }
    }

    public void onDisabledBotContextMenuRequested(ContextMenuEvent event) {
        var selectedBot = tbvDisabledBots.getSelectionModel().getSelectedItem();
        if (selectedBot != null) {
            if (lastOpenedContextMenu != null) {
                lastOpenedContextMenu.hide();
            }
            
            ContextMenu contextMenu = new ContextMenu();
            contextMenu.setStyle("-fx-background-color: black;");
            
            MenuItem deleteItem = new MenuItem("Delete Bot");
            deleteItem.setStyle("-fx-text-fill: white;");
            deleteItem.setOnAction(e -> onStoppedBotDelete());
            
            contextMenu.getItems().addAll(deleteItem);
            lastOpenedContextMenu = contextMenu;
            
            contextMenu.setOnHidden(e -> {
                if (lastOpenedContextMenu == contextMenu) {
                    lastOpenedContextMenu = null;
                }
            });
            
            tbvDisabledBots.setOnMousePressed(e -> {
                if (lastOpenedContextMenu != null) {
                    lastOpenedContextMenu.hide();
                }
            });
            
            contextMenu.show(tbvDisabledBots, event.getScreenX(), event.getScreenY());
        }
    }

    public void onActiveBotStop() {
        var selectedBot = tbvActiveBots.getSelectionModel().getSelectedItem();
        botManagementModule.stopActiveBot(selectedBot);
    }

    public void onStoppedBotDelete() {
        var selectedBot = tbvDisabledBots.getSelectionModel().getSelectedItem();
        botManagementModule.deleteStoppedBot(selectedBot);
    }

    public void handleMinimize() {
        WindowControlsModule.handleMinimize(minimizeBtn);
    }
    
    public void handleMaximize() {
        WindowControlsModule.handleMaximize(maximizeBtn);
    }
    
    public void handleClose() {
        WindowControlsModule.handleClose(closeBtn);
    }

    public void showFileMenu(MouseEvent event) {
        MenuActionsModule.showFileMenu(event, 
            this::onConnectClick,
            this::onDisconnectClick, 
            this::onCreateBotClick,
            this::onSettingsClick,
            this::onExitClick);
    }

    public void showHelpMenu(MouseEvent event) {
        MenuActionsModule.showHelpMenu(event);
    }

    private void refreshTradePane(Long botId) {
        tradePagination.setPageFactory(null);
        if (botId == null) {
            return;
        }

        var pairsCount = connectionManager.getTradeService().getTradePairsCount(botId);
        var pagesCount = pairsCount % 10 == 0
            ? pairsCount / 10 : (pairsCount / 10) + 1;
        tradePagination.setPageFactory(this::getTradePaginationFactory);
        tradePagination.setPageCount((int)pagesCount);
    }

private Disposable subscribeOnOrderEvents() {
    if (!connectionManager.isConnected()) {
        return null;
    }
    return connectionManager.getGridBotService().getOrderObservable()
        .observeOn(Schedulers.io())
        .doOnError(e -> NotificationModule.handleError("Main controller order events: " + e.getMessage(),
            false))
        .subscribe(e -> {
            try {
                var botId = e.getBot().getId();

                if (selectedBot.get() != null && selectedBot.get().getId().equals(botId)) {
                    currentGridTotals = connectionManager.getGridBotService().getGridProfitGroupedByGridPrice(botId);
                    Platform.runLater(() -> {
                        try {
                            var bot = selectedBot.get();
                            this.currentOrders.clear();
                            var activeOrders = ModelMapperModule.map(connectionManager.getOrderService().getActiveOrdersForBot(botId));
                            this.currentOrders.addAll(FXCollections.observableArrayList(activeOrders));

                            var filledUnParentedOrders = connectionManager.getOrderService().findUnParentedFilledBuyOrdersByBotId(botId)
                                .stream()
                                .map(OrderDb::getGridPrice)
                                .collect(Collectors.toSet());
                            var levels = connectionManager.getGridBotService().getGridLevelsForBot(bot.getId());
                            
                            manualSellOrders.clear();
                            var activeOrdersDb = connectionManager.getOrderService().getActiveOrdersForBot(botId);
                            activeOrdersDb.stream()
                                .filter(order -> order.getSide() == modules.TradeModule.OrderSide.SELL)
                                .forEach(order -> manualSellOrders.add(order.getGridBuyPrice()));
                            
                            modules.GridChartModule.drawGridWithProfitInfo(canvasGrid, levels, 
                                currentSymbol.getQuoteAssetPrecision(), filledUnParentedOrders, currentGridTotals, manualSellOrders);
                        } catch (Exception ex) {
                            NotificationModule.handleError("Updates orders exception:" + ex.getMessage(), false);
                        }
                    });
                }
                log.info(String.format("Main Controller: bot order updates received for bot with id = %d", botId));
            } catch (Exception ex) {
                NotificationModule.handleError(String.format("Main Controller: Error during order subscription handle " +
                    "for bot with id: %d: %s", e.getBot().getId(), ex.getMessage()), false);
            }
            }
        );
}

    private Disposable subscribeOnTradeEvents() {
        if (!connectionManager.isConnected()) {
            return null;
        }
        return connectionManager.getTradeService().getTradeObservable()
            .doOnError(e -> NotificationModule.handleError("Main controller trade events: " + e.getMessage(),
                false))
            .subscribe(e -> {
                try {
                    var botId = e.getBotId();
                    if (selectedBot.get() != null && selectedBot.get().getId().equals(botId)
                        && tradePagination.getCurrentPageIndex() == 0) {
                        Platform.runLater(() -> {
                            tradeChangeEvent.setValue(!tradeChangeEvent.getValue());
                            refreshTradePane(botId);
                        });
                    }
                    log.info(String.format("Main Controller: bot trade updates received for bot with id = %d", botId));
                } catch (Exception ex) {
                    NotificationModule.handleError(String.format("Main Controller: Error during trade subscription handle " +
                        "for trade with id: %d: %s", e.getTrade().getFirst().getId(), ex.getMessage()), false);
                }
            });
    }
    
    private Node getTradePaginationFactory(int pageIndex) {
        if (pageIndex < 0 || selectedBot.get() == null) {
            return null;
        }

        var bot = selectedBot.getValue();
        var tradeList = connectionManager.getTradeService().getSortedTrades(bot.getId(), pageIndex + 1, 10);
        if (tradeList == null) {
            return null;
        }

        var tradeListVw = tradeList.stream()
            .map(ModelMapperModule::convertTradeDbToTradeView)
            .toList();
        
        return TradePaginationModule.createTradePaginationFactory(pageIndex, tradeListVw);
    }

    private Symbol symbolForBot(long botId) {
        GridBotDb db = connectionManager.getGridBotService().findBotOrNull(botId);
        if (db == null || !db.isPolymarket()) {
            return null;
        }
        return connectionManager.resolveSymbol(db);
    }

    private static boolean orderSymbolMatchesPolymarketLeg(String orderSymbol, String yesToken, String noToken) {
        if (orderSymbol == null || orderSymbol.isBlank()) {
            return false;
        }
        return (yesToken != null && yesToken.equalsIgnoreCase(orderSymbol))
            || (noToken != null && noToken.equalsIgnoreCase(orderSymbol));
    }

    private void bindBotDetailsFields() {
        lbBotId.textProperty().bind(Bindings.selectString(selectedBot, "id"));
        lbTradePair.textProperty().bind(BindingUtilsModule.getTradePairStringBinding(selectedBot));
        lbPriceRange.textProperty().bind(BindingUtilsModule.getRangePriceStringBinding(selectedBot));
        lbInvestmentSum.textProperty().bind(Bindings.selectString(selectedBot, "investmentSum"));
        lbGridCount.textProperty().bind((Bindings.selectString(selectedBot, "gridsCount")));
        lbCreationDate.textProperty().bind(BindingUtilsModule.getCreationDateStringBinding(selectedBot));
        lbDisablingDate.textProperty().bind(BindingUtilsModule.getDisablingDateStringBinding(selectedBot));
    }

@SneakyThrows
private void botSelectionChangedHandler(ObservableValue<? extends GridBotVw> observable, GridBotVw oldValue, GridBotVw newValue) {
    selectedBot.setValue(newValue);
    if (newValue == null) {
        cleanBotInfo();
        return;
    }
    this.currentSymbol = symbolForBot(newValue.getId());
    if (this.currentSymbol == null) {
        NotificationModule.handleWarning("Бот без данных Polymarket CLOB", true);
        cleanBotInfo();
        return;
    }
    var filledUnParentedOrders = connectionManager.getOrderService().findUnParentedFilledBuyOrdersByBotId(newValue.getId()).stream()
        .map(OrderDb::getGridPrice).collect(Collectors.toSet());
    currentGridTotals = connectionManager.getGridBotService().getGridProfitGroupedByGridPrice(newValue.getId());
    var levels = connectionManager.getGridBotService().getGridLevelsForBot(newValue.getId());
    
    manualSellOrders.clear();
    var activeOrders = connectionManager.getOrderService().getActiveOrdersForBot(newValue.getId());
    activeOrders.stream()
        .filter(order -> order.getSide() == modules.TradeModule.OrderSide.SELL)
        .forEach(order -> manualSellOrders.add(order.getGridBuyPrice()));
    
    levelIndexMap.clear();
    buttonYPositions.clear();
    calculateButtonPositions(levels, filledUnParentedOrders);
    
    modules.GridChartModule.drawGridWithProfitInfo(canvasGrid, levels, 
        currentSymbol.getQuoteAssetPrecision(), filledUnParentedOrders, currentGridTotals, manualSellOrders);
    bindTotals();
    this.currentOrders.clear();
    if (!newValue.getIsDisabled()) {
        var activeOrdersVw = ModelMapperModule.map(activeOrders);
        this.currentOrders.addAll(FXCollections.observableArrayList(activeOrdersVw));
    }
    refreshTradePane(newValue.getId());
}

@SneakyThrows
private void displayBotInfo(GridBotVw botVw) {
    selectedBot.setValue(botVw);
    if (botVw == null) {
        cleanBotInfo();
        return;
    }
    this.currentSymbol = symbolForBot(botVw.getId());
    if (this.currentSymbol == null) {
        NotificationModule.handleWarning("Бот без данных Polymarket CLOB", true);
        cleanBotInfo();
        return;
    }
    var filledUnParentedOrders = connectionManager.getOrderService().findUnParentedFilledBuyOrdersByBotId(botVw.getId())
        .stream().map(OrderDb::getGridPrice).collect(Collectors.toSet());
    currentGridTotals = connectionManager.getGridBotService().getGridProfitGroupedByGridPrice(botVw.getId());
    var levels = connectionManager.getGridBotService().getGridLevelsForBot(botVw.getId());
    
    manualSellOrders.clear();
    var activeOrders = connectionManager.getOrderService().getActiveOrdersForBot(botVw.getId());
    activeOrders.stream()
        .filter(o -> o.getSide() == modules.TradeModule.OrderSide.SELL)
        .forEach(o -> manualSellOrders.add(o.getGridBuyPrice()));
    
    levelIndexMap.clear();
    buttonYPositions.clear();
    calculateButtonPositions(levels, filledUnParentedOrders);
    
    modules.GridChartModule.drawGridWithProfitInfo(canvasGrid, levels, 
        currentSymbol.getQuoteAssetPrecision(), filledUnParentedOrders, currentGridTotals, manualSellOrders);
    bindTotals();
    this.currentOrders.clear();
    if (!botVw.getIsDisabled()) {
        var activeOrdersVw = ModelMapperModule.map(activeOrders);
        this.currentOrders.addAll(FXCollections.observableArrayList(activeOrdersVw));
    }
    refreshTradePane(botVw.getId());
}

private void calculateButtonPositions(List<GridLevelModule> levels, Set<Double> filledUnParentedOrders) {
    if (levels == null || levels.isEmpty()) {
        return;
    }
    
    double canvasHeight = canvasGrid.getHeight();
    final double MARGIN_LEFT = 150;
    final double MARGIN_RIGHT = 150;
    final double MARGIN_TOP = 40;
    final double MARGIN_BOTTOM = 40;
    final double FUNDS_BAR_WIDTH = 60;
    
    double workingWidth = canvasGrid.getWidth() - MARGIN_LEFT - MARGIN_RIGHT;
    double workingHeight = canvasHeight - MARGIN_TOP - MARGIN_BOTTOM;
    
    BigDecimal minPrice = levels.stream()
        .map(level -> level.price)
        .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    
    BigDecimal maxPrice = levels.stream()
        .map(level -> level.price)
        .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    
    BigDecimal priceRange = maxPrice.subtract(minPrice);
    if (priceRange.equals(BigDecimal.ZERO)) {
        priceRange = maxPrice.multiply(new BigDecimal("0.1"));
    }
    
    BigDecimal padding = priceRange.multiply(new BigDecimal("0.05"));
    minPrice = minPrice.subtract(padding);
    maxPrice = maxPrice.add(padding);
    priceRange = maxPrice.subtract(minPrice);
    
    for (int i = 0; i < levels.size(); i++) {
        GridLevelModule level = levels.get(i);
        double buyPrice = level.price.doubleValue();
        
        double buyY = MARGIN_TOP + workingHeight - 
                    ((buyPrice - minPrice.doubleValue()) / priceRange.doubleValue()) * workingHeight;
        
        double buttonY = buyY - 6;
        
        levelIndexMap.put(i, level);
        buttonYPositions.put(i, buttonY);
    }
}

private void handleButtonClick(double clickY) {
    if (selectedBot.get() == null || selectedBot.get().getIsDisabled()) {
        NotificationModule.handleWarning("Выберите активного бота", false);
        return;
    }
    
    final double BUTTON_SIZE = 12;
    
    for (Map.Entry<Integer, Double> entry : buttonYPositions.entrySet()) {
        int levelIndex = entry.getKey();
        double buttonY = entry.getValue();
        
        if (clickY >= buttonY && clickY <= buttonY + BUTTON_SIZE) {
            GridLevelModule level = levelIndexMap.get(levelIndex);
            if (level != null) {
                createManualSellOrder(level);
            }
            return;
        }
    }
}

private void createManualSellOrder(GridLevelModule level) {
    new Thread(() -> {
        try {
            var bot = selectedBot.get();
            if (bot == null) {
                Platform.runLater(() -> 
                    NotificationModule.handleError("Бот не выбран", true));
                return;
            }
            
            GridBotDb botDb = connectionManager.getGridBotService().findBotOrNull(bot.getId());
            
            if (botDb == null || !botDb.isPolymarket()) {
                Platform.runLater(() -> 
                    NotificationModule.handleError("Бот не найден или не Polymarket", true));
                return;
            }
            
            double gridBuyPrice = level.price.doubleValue();
            
            var symbol = connectionManager.resolveSymbol(botDb);
            String yesToken = botDb.getClobYesTokenId();
            String noToken = botDb.getClobNoTokenId();
            
            var levels = connectionManager.getGridBotService().getGridLevelsForBot(botDb.getId());
            
            int currentIndex = -1;
            for (int i = 0; i < levels.size(); i++) {
                if (Math.abs(levels.get(i).price.doubleValue() - gridBuyPrice) < 0.0001) {
                    currentIndex = i;
                    break;
                }
            }
            
            if (currentIndex == -1) {
                Platform.runLater(() -> 
                    NotificationModule.handleError("Уровень грида не найден", true));
                return;
            }
            
            double sellPrice;
            if (currentIndex >= levels.size() - 1) {
                sellPrice = gridBuyPrice * connectionManager.getAppConfigurationService().getGridMultiplier();
            } else {
                sellPrice = levels.get(currentIndex + 1).price.doubleValue();
            }
            
            var adjustedSellPrice = TradingUtilsModule.adjustOrderPrice(symbol, sellPrice);
            
            var activeOrders = connectionManager.getOrderService().getActiveOrdersForBot(botDb.getId());
            
            boolean hasBuyOrder = activeOrders.stream()
                .anyMatch(o -> o.getSide() == OrderSide.BUY
                    && orderSymbolMatchesPolymarketLeg(o.getSymbol(), yesToken, noToken)
                    && Math.abs(o.getGridPrice() - gridBuyPrice) < 0.0001);
            
            if (hasBuyOrder) {
                Platform.runLater(() -> 
                    NotificationModule.handleWarning(String.format(
                        "На уровне %.8f уже есть BUY ордер. Дождитесь его заполнения.", 
                        gridBuyPrice), true));
                return;
            }
            
            boolean hasSellOrderOnBuyLevel = activeOrders.stream()
                .anyMatch(o -> o.getSide() == OrderSide.SELL
                    && o.getGridBuyPrice() != null
                    && orderSymbolMatchesPolymarketLeg(o.getSymbol(), yesToken, noToken)
                    && Math.abs(o.getGridBuyPrice() - gridBuyPrice) < 0.0001);
            
            if (hasSellOrderOnBuyLevel) {
                Platform.runLater(() -> 
                    NotificationModule.handleWarning(String.format(
                        "SELL ордер для BUY уровня %.8f уже существует. Закройте его перед созданием нового.", 
                        gridBuyPrice), true));
                return;
            }
            
            var filledBuys = connectionManager.getOrderService()
                .findUnParentedFilledBuyOrdersByBotId(botDb.getId());
            var filledAtLevel = filledBuys.stream()
                .filter(o -> Math.abs(o.getGridPrice() - gridBuyPrice) < 0.0001)
                .toList();
            String outcomeToken = filledAtLevel.stream()
                .map(OrderDb::getSymbol)
                .filter(s -> s != null && !s.isBlank())
                .findFirst()
                .orElse(yesToken);
            double rawQuantity = filledAtLevel.isEmpty()
                ? level.orderAmount.doubleValue() / 2.0 / gridBuyPrice
                : filledAtLevel.get(0).getExecutedQty() * 0.998;
            double quantity = TradingUtilsModule.adjustOrderQuantity(symbol, rawQuantity).doubleValue();
            
            connectionManager.getOrderService().createOrder(
                botDb,
                outcomeToken,
                OrderSide.SELL,
                OrderType.LIMIT_MAKER,
                adjustedSellPrice.doubleValue(),
                quantity,
                adjustedSellPrice.doubleValue(),
                gridBuyPrice
            );
            
            manualSellOrders.add(gridBuyPrice);
            
            Platform.runLater(() -> {
                NotificationModule.handleInfo(String.format(
                    "SELL ордер создан: BUY уровень %.8f, SELL цена %.8f, количество %.8f", 
                    gridBuyPrice, adjustedSellPrice.doubleValue(), quantity));
                displayBotInfo(bot);
            });
            
        } catch (Exception e) {
            Platform.runLater(() -> 
                NotificationModule.handleError("Ошибка создания SELL ордера: " + e.getMessage(), true));
        }
    }).start();
}

   private void bindTotals() {
       var bot = selectedBot.get();
       if (bot == null) return;
       
       lbTotalProfit.textProperty().unbind();
       if (!bot.getIsDisabled()) {
           lbTotalProfit.textProperty().bind(Bindings.createStringBinding(() -> 
               connectionManager.getGridBotService().getTotalProfit(bot.getId()).toPlainString(),
               connectionManager.getGridBotService().getBotWorker(bot.getId()).getCurrentAssetPriceProperty()));
       } else {
           lbTotalProfit.textProperty().bind(Bindings.createStringBinding(() ->
               bot.getTotals() == null ? "" : Double.toString(bot.getTotals().getTotalProfit()),
               tbvDisabledBots.getSelectionModel().selectedIndexProperty()));
       }
       
       lbGridProfit.textProperty().unbind();
       if (!bot.getIsDisabled()) {
           lbGridProfit.textProperty().bind(Bindings.createStringBinding(() -> 
               connectionManager.getGridBotService().getGridProfit(bot.getId()).toPlainString(),
               tbvActiveBots.getSelectionModel().selectedIndexProperty(), this.tradeChangeEvent));
       } else {
           lbGridProfit.textProperty().bind(Bindings.createStringBinding(() ->
               bot.getTotals() == null ? "" : Double.toString(bot.getTotals().getGridProfit()),
               tbvDisabledBots.getSelectionModel().selectedIndexProperty()));
       }
       
       lbFloatingProfit.textProperty().unbind();
       if (!bot.getIsDisabled()) {
           lbFloatingProfit.textProperty().bind(Bindings.createStringBinding(() ->
               connectionManager.getGridBotService().getFloatingProfit(bot.getId()).toPlainString(),
               connectionManager.getGridBotService().getBotWorker(bot.getId()).getCurrentAssetPriceProperty()));
       } else {
           lbFloatingProfit.textProperty().bind(Bindings.createStringBinding(() ->
               bot.getTotals() == null ? "" : Double.toString(bot.getTotals().getFloatingProfit()),
               tbvDisabledBots.getSelectionModel().selectedIndexProperty()));
       }
   }

   private void cleanBotInfo() {
       modules.GridChartModule.cleanCanvas(canvasGrid);
       currentOrders.clear();
       refreshTradePane(null);
   }

   public void cleanupResources() {
       if (resourcesCleanedUp) {
           return;
       }
       resourcesCleanedUp = true;
       try {
           if (gridPreviewListener != null) {
               GridPreviewServiceModule.removeListener(gridPreviewListener);
           }
           
           if (activeBotList != null) {
               activeBotList.clear();
           }

           if (this.subscribeOnOrderEventsDescriptor != null) {
               this.subscribeOnOrderEventsDescriptor.dispose();
           }
           if (this.subscribeOnTradeEventsDescriptor != null) {
               this.subscribeOnTradeEventsDescriptor.dispose();
           }

           if (connectionManager != null) {
               connectionManager.disconnectFromPolymarket();
           }
           
           NotificationSubscriptionModule.unregisterStatusListView(lvStatus);
           
       } catch (RuntimeException e) {
           NotificationModule.handleError("Error during resource cleanup:" + e.getMessage(), true);
       }
   }

/**
 * Инициализация модуля статистики
 */
private void initializeStatisticModule() {
    try {
        var sessionFactory = connectionManager.getSessionFactory();
        var statisticRepository = new StatisticRepositoryModule(sessionFactory);
        var tradeRepository = new TradeRepositoryModule(sessionFactory);
        var orderRepository = new OrderRepositoryModule(sessionFactory);
        
        // Не передаем gridBotService сейчас - будем передавать при вызове
        statisticModule = new StatisticModule(statisticRepository, tradeRepository, 
            orderRepository, null);
        
        // Инициализируем таблицу статистики
        initializeStatisticTable();
        
    } catch (Exception e) {
        NotificationModule.handleError("Error initializing statistic module: " + e.getMessage(), true);
    }
}

private void initializeStatisticTable() {
    try {
        log.info("Creating interactive statistic table with ObservableList");
        
        statisticList = FXCollections.observableArrayList();
        
        // Используем StatisticWindowModule для полной конфигурации
        StatisticWindowModule.configureStatisticTable(tbvStatistic, statisticList, null);
        
        log.info("Interactive statistic table initialized");
        
    } catch (Exception e) {
        NotificationModule.handleError("Error initializing statistic table: " + e.getMessage(), true);
        log.error("Error initializing statistic table", e);
    }
}

private void refreshStatisticData() {
    var logger = org.apache.logging.log4j.LogManager.getLogger(MainControllerModule.class);
    
    try {
        logger.info("=== REFRESH STATISTIC DATA START ===");
        
        if (statisticList == null) {
            logger.error("statisticList is NULL!");
            return;
        }
        
        logger.info("Fetching all statistics from statisticModule...");
        var statistics = statisticModule.getAllStatistics();
        logger.info("Retrieved {} statistics", statistics.size());
        
        // ПОЛНАЯ ОЧИСТКА И ОБНОВЛЕНИЕ
        logger.info("Clearing and refreshing table...");
        statisticList.clear();
        logger.info("statisticList cleared");
        
        statisticList.addAll(statistics);
        logger.info("statisticList updated with {} new records", statistics.size());
        
        tbvStatistic.getSelectionModel().clearSelection();
        tbvStatistic.refresh();
        logger.info("Table refreshed");
        
        logger.info("=== REFRESH STATISTIC DATA SUCCESS ===");
        logger.info("Statistic list now contains {} records", statisticList.size());
        
    } catch (Exception e) {
        logger.error("=== REFRESH STATISTIC DATA FAILED ===", e);
        logger.error("Error: {}", e.getMessage());
        e.printStackTrace();
        NotificationModule.handleError("Error refreshing statistic data: " + e.getMessage(), false);
    }
}

/**
 * Сброс статистики активного бота
 */
public void onResetBotStatistics() {
    var selectedBot = tbvActiveBots.getSelectionModel().getSelectedItem();
    if (selectedBot == null) {
        NotificationModule.handleWarning("Пожалуйста, выберите бота для сброса статистики", true);
        return;
    }
    
    if (selectedBot.getIsDisabled()) {
        NotificationModule.handleWarning("Невозможно сбросить статистику остановленного бота", true);
        return;
    }
    
    if (!connectionManager.isConnected()) {
        NotificationModule.handleWarning("Нет подключения к Polymarket", true);
        return;
    }
    
    try {
        var dialog = ComponentUtilsModule.getConfirmationDialog(String.format(
            "Сбросить статистику бота %d (%s)?\n\n" +
            "Текущая статистика будет сохранена в разделе 'Statistic',\n" +
            "а торговые данные обнулены. Бот продолжит работу с чистой статистикой.",
            selectedBot.getId(), selectedBot.getTradingPair()));

        if (dialog.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) == javafx.scene.control.ButtonType.OK) {
            resetBotStatisticsInBackground(selectedBot);
        }
        
    } catch (Exception e) {
        NotificationModule.handleError("Error showing reset confirmation: " + e.getMessage(), true);
    }
}

private void resetBotStatisticsInBackground(GridBotVw selectedBot) {
    var logger = org.apache.logging.log4j.LogManager.getLogger(MainControllerModule.class);
    
    new Thread(() -> {
        try {
            logger.info("=== RESET IN BACKGROUND START ===");
            logger.info("Selected bot ID: {}", selectedBot.getId());
            
            // Получаем полный объект бота из базы
            logger.info("Fetching full bot from database...");
            var gridBotRepository = new GridBotRepositoryModule(connectionManager.getSessionFactory());
            var fullBot = gridBotRepository.findAllBots().stream()
                .filter(bot -> bot.getId().equals(selectedBot.getId()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Бот не найден в базе данных"));
            
            logger.info("Full bot found: {}", fullBot.getId());
            
            // Создаем новый StatisticModule с актуальным GridBotService
            logger.info("Creating new StatisticModule...");
            var sessionFactory = connectionManager.getSessionFactory();
            var statisticRepository = new StatisticRepositoryModule(sessionFactory);
            var tradeRepository = new TradeRepositoryModule(sessionFactory);
            var orderRepository = new OrderRepositoryModule(sessionFactory);
            var tempStatisticModule = new StatisticModule(statisticRepository, tradeRepository, 
                orderRepository, connectionManager.getGridBotService());
            
            logger.info("StatisticModule created successfully");
            
            // Сбрасываем статистику
            logger.info("Calling resetBotStatistics...");
            tempStatisticModule.resetBotStatistics(fullBot);
            
            logger.info("resetBotStatistics completed successfully");
            
            Platform.runLater(() -> {
                logger.info("=== UI UPDATE START ===");
                
                try {
                    logger.info("Refreshing statistic data from database...");
                    refreshStatisticData();
                    
                    logger.info("Statistic list now has {} items", statisticList != null ? statisticList.size() : 0);
                    
                    logger.info("Updating bot info display...");
                    displayBotInfo(selectedBot);
                    
                    logger.info("=== UI UPDATE SUCCESS ===");
                    NotificationModule.handleInfo("Статистика бота " + selectedBot.getId() + " успешно сброшена");
                    
                } catch (Exception uiError) {
                    logger.error("Error in UI update: {}", uiError.getMessage(), uiError);
                    NotificationModule.handleError("UI Error: " + uiError.getMessage(), true);
                }
            });
            
            logger.info("=== RESET IN BACKGROUND SUCCESS ===");
            
        } catch (Exception e) {
            logger.error("=== RESET IN BACKGROUND FAILED ===", e);
            logger.error("Background thread error: {}", e.getMessage());
            e.printStackTrace();
            
            Platform.runLater(() -> {
                NotificationModule.handleError("Ошибка сброса статистики: " + e.getMessage(), true);
            });
        }
    }).start();
}

}