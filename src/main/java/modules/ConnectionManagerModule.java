package modules;

import com.alex.andreiev.bn.gridbot.core.BaseModule;
import com.alex.andreiev.bn.gridbot.core.Utils;
import com.alex.andreiev.bn.gridbot.polymarket.ClobPublicClient;
import com.alex.andreiev.bn.gridbot.polymarket.CyrillicLatinSearchUtil;
import com.alex.andreiev.bn.gridbot.polymarket.GammaMarketsClient;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketBridgeProcess;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketCreds;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketEvmAddressNormalizer;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketKeyNormalizer;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketMarketRow;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSession;
import com.alex.andreiev.bn.gridbot.polymarket.PolymarketSymbolFactory;
import com.alex.andreiev.bn.gridbot.service.GridBotService;
import com.alex.andreiev.bn.gridbot.service.OrderService;
import com.alex.andreiev.bn.gridbot.service.TradeService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import modules.ModelDbModule.GridBotDb;
import modules.SymbolModule.Symbol;

import org.hibernate.SessionFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Подключение к Polymarket CLOB (Polygon mainnet) и инициализация сервисов.
 */
public class ConnectionManagerModule extends BaseModule {

    private static final ObjectMapper JSON = new ObjectMapper();

    private AppConfigurationServiceModule appConfigurationService;
    private PolymarketSession polymarketSession;
    private ClobPublicClient clobPublicClient;
    /** Для полнотекстового поиска рынков (Gamma public-search) пока сессия активна. */
    private volatile GammaMarketsClient gammaMarketsClient;
    private List<PolymarketMarketRow> polymarketMarkets = new ArrayList<>();
    private OrderService orderService;
    private GridBotService gridBotService;
    private TradeService tradeService;
    private ReportServiceModule reportService;
    /** Последний снимок USDC collateral/allowance (если уже запрашивали). */
    private volatile OrderService.CollateralBalanceUsdc lastCollateralBalanceUsdc;
    /** Адрес funder, который реально использован при последнем подключении. */
    private volatile String lastFunderAddressUsed;
    /** Адрес контракта collateral token, который использует CLOB на этой сети. */
    private volatile String lastCollateralTokenAddress;
    /** Адрес exchange (v1) — возможный spender для approve collateral. */
    private volatile String lastExchangeV1Address;
    /** Адрес exchangeV2 (spender для approve collateral). */
    private volatile String lastExchangeV2Address;
    /** Polymarket proxy wallet address для signer (если удалось вычислить). */
    private volatile String lastProxyWalletAddress;
    /** Signer EOA address (derived from private key / mnemonic). */
    private volatile String lastSignerAddress;
    /** On-chain баланс collateral token на signer EOA (в токенах). */
    private volatile Double lastSignerCollateralWalletBalance;
    /** On-chain баланс collateral token на proxy wallet (в токенах). */
    private volatile Double lastProxyCollateralWalletBalance;
    /** Последний on-chain баланс collateral token на funder (в токенах, с decimals=6). */
    private volatile Double lastCollateralWalletBalance;
    /** Последний on-chain allowance collateral token на exchangeV2 (в токенах, decimals=6). */
    private volatile Double lastCollateralWalletAllowanceToExchangeV2;
    /** Последний on-chain allowance raw (uint256) collateral token на exchangeV2. */
    private volatile String lastCollateralWalletAllowanceRawToExchangeV2;
    /** Последний on-chain allowance collateral token на exchange(v1) (в токенах, decimals=6). */
    private volatile Double lastCollateralWalletAllowanceToExchangeV1;

    private final BooleanProperty isConnected = new SimpleBooleanProperty(false);
    private boolean isConnecting = false;

    private Consumer<Boolean> progressCallback;
    private Consumer<Boolean> connectionResultCallback;
    private static final int MAX_AUTO_CONNECT_ATTEMPTS = 3;
    private static final int RETRY_DELAY_SECONDS = 30;

    private StatisticRepositoryModule statisticRepository;
    private SessionFactory sessionFactory;
    private final String databasePath;

    public ConnectionManagerModule() {
        this("db/.db");
    }

    public ConnectionManagerModule(String databasePath) {
        super("ConnectionManager");
        this.databasePath = databasePath != null && !databasePath.isBlank() ? databasePath : "db/.db";
    }

    @Override
    public void initialize() throws Exception {
        Utils.log("Инициализация модуля управления подключением...");
        sessionFactory = new HibernateConfigurationModule(databasePath).getSessionFactory();
        if (TradingDataPurgeModule.isPurgeOnStartRequested()) {
            TradingDataPurgeModule.purgeAll(sessionFactory);
            Utils.log("Очищены все боты и торговые данные (gridbot.purgeBotsOnStart=true или GRIDBOT_PURGE_BOTS=1). "
                + "Настройки Polymarket сохранены.");
        }
        var appPropertyRepository = new AppPropertyRepositoryModule(sessionFactory);
        appConfigurationService = new AppConfigurationServiceModule(appPropertyRepository);
        isInitialized = true;
        Utils.log("Модуль управления подключением инициализирован");
    }

    @Override
    public String[] getDependencies() {
        return new String[]{"AppConfigurationService", "HibernateConfiguration", "Notification"};
    }

    @Override
    public int getLoadPriority() {
        return 120;
    }

    public void setProgressCallback(Consumer<Boolean> callback) {
        this.progressCallback = callback;
    }

    public void setConnectionResultCallback(Consumer<Boolean> callback) {
        this.connectionResultCallback = callback;
    }

    public CompletableFuture<Boolean> tryAutoConnect() {
        String funder = appConfigurationService.getPolymarketFunderAddress();
        String pk = appConfigurationService.getPolymarketPrivateKey();
        if (funder == null || funder.trim().isEmpty() || pk == null || pk.trim().isEmpty()) {
            Utils.log("Polymarket ключи не найдены — автоподключение пропущено");
            return CompletableFuture.completedFuture(false);
        }
        Utils.log("Запуск автоподключения к Polymarket...");
        if (progressCallback != null) {
            Platform.runLater(() -> progressCallback.accept(true));
        }
        return tryAutoConnectWithRetries(1);
    }

    private CompletableFuture<Boolean> tryAutoConnectWithRetries(int attempt) {
        Utils.log(String.format("Автоподключение Polymarket: попытка %d/%d", attempt, MAX_AUTO_CONNECT_ATTEMPTS));
        Platform.runLater(() -> NotificationModule.handleInfo(
            String.format("Подключение к Polymarket (попытка %d/%d)...", attempt, MAX_AUTO_CONNECT_ATTEMPTS)));

        return connectToPolymarket()
            .thenCompose(success -> {
                if (success) {
                    Platform.runLater(() -> {
                        if (progressCallback != null) {
                            progressCallback.accept(false);
                        }
                        if (connectionResultCallback != null) {
                            connectionResultCallback.accept(true);
                        }
                        NotificationModule.handleInfo("Автоматически подключено к Polymarket");
                    });
                    return CompletableFuture.completedFuture(true);
                } else if (attempt < MAX_AUTO_CONNECT_ATTEMPTS) {
                    return CompletableFuture.runAsync(() -> {
                        try {
                            Thread.sleep(RETRY_DELAY_SECONDS * 1000L);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }).thenCompose(v -> tryAutoConnectWithRetries(attempt + 1));
                } else {
                    Platform.runLater(() -> {
                        if (progressCallback != null) {
                            progressCallback.accept(false);
                        }
                        if (connectionResultCallback != null) {
                            connectionResultCallback.accept(false);
                        }
                        NotificationModule.handleWarning(
                            "Не удалось автоматически подключиться к Polymarket после "
                                + MAX_AUTO_CONNECT_ATTEMPTS + " попыток.", false);
                    });
                    return CompletableFuture.completedFuture(false);
                }
            })
            .exceptionally(throwable -> {
                Utils.logWarning("Ошибка автоподключения: " + throwable.getMessage());
                Platform.runLater(() -> {
                    if (progressCallback != null) {
                        progressCallback.accept(false);
                    }
                    if (connectionResultCallback != null) {
                        connectionResultCallback.accept(false);
                    }
                });
                return false;
            });
    }

    public void handleConnection() {
        if (isConnected.get()) {
            Utils.logWarning("Уже подключено к Polymarket");
            return;
        }
        if (progressCallback != null) {
            Platform.runLater(() -> progressCallback.accept(true));
        }
        connectToPolymarket()
            .thenAccept(success -> Platform.runLater(() -> {
                if (progressCallback != null) {
                    progressCallback.accept(false);
                }
                if (connectionResultCallback != null) {
                    connectionResultCallback.accept(success);
                }
                if (success) {
                    NotificationModule.handleInfo("Подключено к Polymarket");
                } else {
                    NotificationModule.handleError("Не удалось подключиться к Polymarket", true);
                }
            }))
            .exceptionally(t -> {
                Platform.runLater(() -> {
                    if (progressCallback != null) {
                        progressCallback.accept(false);
                    }
                    NotificationModule.handleError("Ошибка подключения: " + t.getMessage(), true);
                    if (connectionResultCallback != null) {
                        connectionResultCallback.accept(false);
                    }
                });
                return null;
            });
    }

    public CompletableFuture<Boolean> connectToPolymarket() {
        if (isConnecting || isConnected.get()) {
            return CompletableFuture.completedFuture(isConnected.get());
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                isConnecting = true;
                Platform.runLater(() -> NotificationModule.handleInfo("Подключение к Polymarket CLOB..."));
                PolymarketBridgeProcess.ensureNodeModulesPresent();

                var session = new PolymarketSession();
                String rawSecret = appConfigurationService.getPolymarketPrivateKey();
                String derivedAddressFromMnemonic = null;
                if (looksLikeMnemonic(rawSecret)) {
                    ObjectNode wreq = JSON.createObjectNode();
                    wreq.put("action", "walletFromMnemonic");
                    wreq.put("mnemonic", rawSecret.trim());
                    // default: m/44'/60'/0'/0/0
                    JsonNode wout = PolymarketBridgeProcess.run(wreq);
                    String pk = wout.path("privateKey").asText("");
                    derivedAddressFromMnemonic = wout.path("address").asText("");
                    session.setPrivateKey(PolymarketKeyNormalizer.normalizeEvmPrivateKey(pk));
                } else {
                    session.setPrivateKey(PolymarketKeyNormalizer.normalizeEvmPrivateKey(rawSecret));
                }

                // EOA-only режим: funder всегда = signer (EOA из seed phrase/private key),
                // чтобы approve и торговля были возможны из приложения.
                // В этом режиме переводите PUSD на EOA, а не на proxy.
                session.setFunderAddress(derivedAddressFromMnemonic != null && !derivedAddressFromMnemonic.isBlank()
                    ? derivedAddressFromMnemonic
                    : "");
                lastFunderAddressUsed = session.getFunderAddress();
                session.setSignatureType(0);
                session.setClobHost("https://clob.polymarket.com");
                session.setChainId(137);

                // Контракт collateral token (для диагностики "почему 0").
                try {
                    ObjectNode cfgReq = JSON.createObjectNode();
                    cfgReq.put("action", "contractConfig");
                    cfgReq.put("chainId", session.getChainId());
                    JsonNode cfgOut = PolymarketBridgeProcess.run(cfgReq);
                    String coll = cfgOut.path("collateral").asText("");
                    String ex1 = cfgOut.path("exchange").asText("");
                    String ex2 = cfgOut.path("exchangeV2").asText("");
                    lastCollateralTokenAddress = coll != null && !coll.isBlank() ? coll : null;
                    lastExchangeV1Address = ex1 != null && !ex1.isBlank() ? ex1 : null;
                    lastExchangeV2Address = ex2 != null && !ex2.isBlank() ? ex2 : null;
                } catch (Exception e) {
                    lastCollateralTokenAddress = null;
                    lastExchangeV1Address = null;
                    lastExchangeV2Address = null;
                }

                ObjectNode signerReq = JSON.createObjectNode();
                signerReq.put("action", "signerAddress");
                signerReq.put("privateKey", session.getPrivateKey());
                JsonNode signerOut = PolymarketBridgeProcess.run(signerReq);
                String signerAddr = signerOut.path("address").asText("").toLowerCase();
                lastSignerAddress = (signerAddr != null && !signerAddr.isBlank()) ? signerAddr : null;
                // В EOA-only режиме funder всегда signer.
                session.setFunderAddress(signerAddr);
                session.setSignatureType(0);
                lastFunderAddressUsed = signerAddr;
                lastProxyWalletAddress = null;
                lastProxyCollateralWalletBalance = null;
                // Для подсказки в UI оставляем on-chain баланс signer (если получится).
                if (lastCollateralTokenAddress != null && !lastCollateralTokenAddress.isBlank()) {
                    String spender = lastExchangeV2Address;
                    lastSignerCollateralWalletBalance = tryFetchErc20BalanceTokens(lastCollateralTokenAddress, signerAddr, spender);
                } else {
                    lastSignerCollateralWalletBalance = null;
                }

                ObjectNode derive = JSON.createObjectNode();
                derive.put("action", "derive");
                derive.put("privateKey", session.getPrivateKey());
                derive.put("funderAddress", session.getFunderAddress());
                derive.put("signatureType", session.getSignatureType());
                derive.put("host", session.getClobHost());
                derive.put("chainId", session.getChainId());

                JsonNode root = PolymarketBridgeProcess.run(derive);
                PolymarketCreds creds = PolymarketCreds.fromBridgeJson(root.get("creds"));
                if (creds == null || creds.getKey() == null || creds.getKey().isBlank()) {
                    throw new IllegalStateException("polymarket bridge: ответ без creds или без key");
                }
                session.setCreds(creds);
                polymarketSession = session;
                clobPublicClient = new ClobPublicClient(session.getClobHost());

                var gamma = new GammaMarketsClient("https://gamma-api.polymarket.com", session.getClobHost());
                polymarketMarkets = gamma.listActiveMarkets(80);
                gammaMarketsClient = gamma;

                initializeServices();
                isConnected.set(true);
                Platform.runLater(() -> NotificationModule.handleInfo("Polymarket: сессия и рынки загружены"));
                fetchAndNotifyCollateralBalanceAfterConnect();
                return true;
            } catch (Exception e) {
                Utils.logError("Ошибка подключения к Polymarket: " + e.getMessage());
                Platform.runLater(() -> NotificationModule.handleError("Polymarket: " + e.getMessage(), true));
                cleanupResources();
                return false;
            } finally {
                isConnecting = false;
            }
        });
    }

    private static boolean looksLikeMnemonic(String s) {
        if (s == null) {
            return false;
        }
        String t = s.trim();
        if (t.isEmpty()) {
            return false;
        }
        // грубая эвристика: 12+ слов, разделённых пробелами
        String[] parts = t.split("\\s+");
        return parts.length >= 12;
    }

    private static Double tryFetchErc20BalanceTokens(String tokenAddress, String owner, String spender) {
        try {
            ObjectNode req = JSON.createObjectNode();
            req.put("action", "erc20Balance");
            req.put("chainId", 137);
            req.put("tokenAddress", tokenAddress);
            req.put("owner", owner);
            if (spender != null && !spender.isBlank()) {
                req.put("spender", spender);
            }
            req.put("decimals", 6);
            JsonNode out = PolymarketBridgeProcess.run(req);
            String balStr = out.path("balance").asText("");
            if (balStr == null || balStr.isBlank()) {
                return 0.0;
            }
            return Double.parseDouble(balStr);
        } catch (Exception e) {
            return null;
        }
    }

    private static Double tryFetchErc20AllowanceTokens(String tokenAddress, String owner, String spender) {
        if (spender == null || spender.isBlank()) {
            return null;
        }
        try {
            ObjectNode req = JSON.createObjectNode();
            req.put("action", "erc20Balance");
            req.put("chainId", 137);
            req.put("tokenAddress", tokenAddress);
            req.put("owner", owner);
            req.put("spender", spender);
            req.put("decimals", 6);
            JsonNode out = PolymarketBridgeProcess.run(req);
            String aStr = out.path("allowance").asText("");
            if (aStr == null || aStr.isBlank()) {
                return 0.0;
            }
            return Double.parseDouble(aStr);
        } catch (Exception e) {
            return null;
        }
    }

    /** Совместимость со старым UI — вызывает Polymarket. */
    public CompletableFuture<Boolean> connectToBinance() {
        return connectToPolymarket();
    }

    public void disconnectFromPolymarket() {
        try {
            cleanupResources();
            isConnected.set(false);
            polymarketSession = null;
            polymarketMarkets = Collections.emptyList();
            Platform.runLater(() -> NotificationModule.handleInfo("Отключено от Polymarket"));
        } catch (Exception e) {
            Utils.logError("Ошибка отключения: " + e.getMessage());
        }
    }

    public void disconnectFromBinance() {
        disconnectFromPolymarket();
    }

    private void initializeServices() throws Exception {
        Utils.log("Инициализация сервисов после подключения к Polymarket...");
        if (sessionFactory == null) {
            throw new IllegalStateException("SessionFactory не инициализирован");
        }
        var orderRepository = new OrderRepositoryModule(sessionFactory);
        var gridBotRepository = new GridBotRepositoryModule(sessionFactory);
        var tradeRepository = new TradeRepositoryModule(sessionFactory);
        var totalsRepository = new TotalsRepositoryModule(sessionFactory);
        statisticRepository = new StatisticRepositoryModule(sessionFactory);

        orderService = new OrderService(polymarketSession, orderRepository,
            appConfigurationService.getOrderStatusCheckTimeout());
        tradeService = new TradeService(tradeRepository, orderService);
        gridBotService = new GridBotService(clobPublicClient, gridBotRepository, totalsRepository,
            orderService, appConfigurationService, appConfigurationService.getBotPriceCheckTimeout());
        reportService = new ReportServiceModule(gridBotRepository, tradeRepository,
            orderRepository, gridBotService, null);
        Utils.log("Сервисы Polymarket инициализированы");
    }

    /**
     * После коннекта показываем баланс/allowance сразу, без создания бота.
     * Ошибка запроса баланса не должна валить подключение.
     */
    private void fetchAndNotifyCollateralBalanceAfterConnect() {
        try {
            if (orderService == null) {
                return;
            }
            var snap = orderService.fetchCollateralBalanceUsdc();
            lastCollateralBalanceUsdc = snap;
            Platform.runLater(() -> NotificationModule.handleInfo(String.format(
                "CLOB reported collateral: баланс ≈ %.4f, allowance ≈ %.4f.",
                snap.balanceUsdc(), snap.allowanceUsdc())));

            // Доп. диагностика: on-chain баланс collateral token (PUSD) на funder.
            String funder = lastFunderAddressUsed;
            String token = lastCollateralTokenAddress;
            if (funder != null && !funder.isBlank() && token != null && !token.isBlank()) {
                try {
                    // Allowance может быть выставлен на exchange(v1) или exchangeV2 — проверяем оба.
                    Double allowanceV1 = null;
                    if (lastExchangeV1Address != null && !lastExchangeV1Address.isBlank()) {
                        allowanceV1 = tryFetchErc20AllowanceTokens(token, funder, lastExchangeV1Address);
                    }
                    lastCollateralWalletAllowanceToExchangeV1 = allowanceV1;

                    ObjectNode req = JSON.createObjectNode();
                    req.put("action", "erc20Balance");
                    req.put("chainId", 137);
                    req.put("tokenAddress", token);
                    req.put("owner", funder);
                    if (lastExchangeV2Address != null && !lastExchangeV2Address.isBlank()) {
                        req.put("spender", lastExchangeV2Address);
                    }
                    req.put("decimals", 6);
                    JsonNode out = PolymarketBridgeProcess.run(req);
                    String balStr = out.path("balance").asText("");
                    Double bal = null;
                    try {
                        if (balStr != null && !balStr.isBlank()) {
                            bal = Double.parseDouble(balStr);
                        }
                    } catch (NumberFormatException ignore) {}
                    lastCollateralWalletBalance = bal;
                    if (bal != null) {
                        double allowance = 0.0;
                        try {
                            String aStr = out.path("allowance").asText("");
                            if (aStr != null && !aStr.isBlank()) {
                                allowance = Double.parseDouble(aStr);
                            }
                        } catch (NumberFormatException ignore) {}
                        lastCollateralWalletAllowanceToExchangeV2 = allowance;
                        String aRaw = out.path("allowanceRaw").asText("");
                        lastCollateralWalletAllowanceRawToExchangeV2 = (aRaw != null && !aRaw.isBlank()) ? aRaw : null;
                        final double balFinal = bal;
                        final double finalAllowance = allowance;
                        final String allowanceHuman = formatAllowanceHuman(lastCollateralWalletAllowanceRawToExchangeV2,
                            finalAllowance);
                        final Double allowanceV1Final = allowanceV1;
                        Platform.runLater(() -> NotificationModule.handleInfo(String.format(
                            java.util.Locale.US,
                            "On-chain collateral token на funder: баланс ≈ %.4f, allowance(exchangeV2) ≈ %s, allowance(exchangeV1) ≈ %s.",
                            balFinal,
                            allowanceHuman,
                            allowanceV1Final == null ? "—" : String.format(java.util.Locale.US, "%.4f", allowanceV1Final))));
                        if (balFinal > 0.0 && finalAllowance <= 0.0) {
                            final int sigType = polymarketSession != null ? polymarketSession.getSignatureType() : 0;
                            Platform.runLater(() -> NotificationModule.handleWarning(
                                sigType == 0
                                    ? "PUSD есть, но allowance=0. Нажмите Approve (PUSD→ExchangeV2) и повторите запуск бота."
                                    : "PUSD есть на proxy wallet, но allowance=0. Approve из приложения возможен только для EOA. "
                                        + "Сделайте approve из proxy (обычно через Polymarket web) или переведите PUSD на EOA и используйте signatureType=0.",
                                false));
                        }
                    }
                } catch (Exception e) {
                    String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    Utils.logWarning("On-chain collateral token balance failed: " + msg);
                    Platform.runLater(() -> NotificationModule.handleWarning(
                        "On-chain PUSD balance: не удалось получить (RPC) — " + msg, false));
                }
            }
        } catch (Exception e) {
            Utils.logWarning("Не удалось загрузить USDC balance/allowance: " + e.getMessage());
            Platform.runLater(() -> NotificationModule.handleWarning(
                "USDC: не удалось загрузить balance/allowance — " + e.getMessage(), false));
        }
    }

    /**
     * Делает approve(collateral token -> exchangeV2) на max uint256 и обновляет балансы.
     * Использует мнемонику из настроек (mnemonic-only режим).
     */
    public CompletableFuture<Boolean> approveCollateralMaxAsync() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (!isConnected.get()) {
                    throw new IllegalStateException("Нет подключения к Polymarket");
                }
                String mnemonic = appConfigurationService != null ? appConfigurationService.getPolymarketPrivateKey() : null;
                if (mnemonic == null || mnemonic.isBlank() || !looksLikeMnemonic(mnemonic)) {
                    throw new IllegalArgumentException("Seed phrase не задана (или не похожа на мнемонику)");
                }
                String funder = lastFunderAddressUsed;
                if (funder == null || funder.isBlank()) {
                    throw new IllegalStateException("Неизвестен адрес funder");
                }
                String token = lastCollateralTokenAddress;
                String spender = lastExchangeV2Address;
                if (token == null || token.isBlank() || spender == null || spender.isBlank()) {
                    // пробуем обновить конфиг
                    ObjectNode cfgReq = JSON.createObjectNode();
                    cfgReq.put("action", "contractConfig");
                    cfgReq.put("chainId", 137);
                    JsonNode cfgOut = PolymarketBridgeProcess.run(cfgReq);
                    String coll = cfgOut.path("collateral").asText("");
                    String ex2 = cfgOut.path("exchangeV2").asText("");
                    token = coll != null && !coll.isBlank() ? coll : token;
                    spender = ex2 != null && !ex2.isBlank() ? ex2 : spender;
                    lastCollateralTokenAddress = token;
                    lastExchangeV2Address = spender;
                }
                if (token == null || token.isBlank() || spender == null || spender.isBlank()) {
                    throw new IllegalStateException("Не удалось определить token/spender для approve");
                }

                // derive privateKey from mnemonic
                ObjectNode wreq = JSON.createObjectNode();
                wreq.put("action", "walletFromMnemonic");
                wreq.put("mnemonic", mnemonic.trim());
                JsonNode wout = PolymarketBridgeProcess.run(wreq);
                String pk = wout.path("privateKey").asText("");
                if (pk == null || pk.isBlank()) {
                    throw new IllegalStateException("Не удалось получить privateKey из мнемоники");
                }
                ObjectNode signerReq = JSON.createObjectNode();
                signerReq.put("action", "signerAddress");
                signerReq.put("privateKey", pk);
                JsonNode signerOut = PolymarketBridgeProcess.run(signerReq);
                String signerAddr = signerOut.path("address").asText("").toLowerCase();
                if (!signerAddr.equalsIgnoreCase(funder)) {
                    throw new IllegalStateException(
                        "Approve доступен только когда funder = signer EOA. Сейчас funder=" + funder + ", signer=" + signerAddr
                            + ". Если funder — proxy wallet, сделайте approve из кошелька для proxy или переведите PUSD на EOA.");
                }

                Platform.runLater(() -> NotificationModule.handleInfo("Approve PUSD → ExchangeV2: отправка транзакции..."));
                ObjectNode areq = JSON.createObjectNode();
                areq.put("action", "erc20Approve");
                areq.put("chainId", 137);
                areq.put("privateKey", pk);
                areq.put("tokenAddress", token);
                areq.put("spender", spender);
                areq.put("decimals", 6);
                // amount omitted => max uint256
                JsonNode aout = PolymarketBridgeProcess.run(areq);
                String tx = aout.path("txHash").asText("");
                String st = aout.path("status").asText("");
                Platform.runLater(() -> NotificationModule.handleInfo(
                    "Approve подтверждён. tx=" + tx + (st != null && !st.isBlank() ? (" status=" + st) : "")));

                // обновляем балансы
                fetchAndNotifyCollateralBalanceAfterConnect();
                return true;
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                Platform.runLater(() -> NotificationModule.handleError("Approve failed: " + msg, true));
                return false;
            }
        });
    }

    public StatisticRepositoryModule getStatisticRepository() {
        return statisticRepository;
    }

    private void cleanupResources() {
        gammaMarketsClient = null;
        try {
            if (gridBotService != null) {
                gridBotService.shutdown();
                gridBotService = null;
            }
            if (tradeService != null) {
                tradeService.shutdown();
                tradeService = null;
            }
            if (orderService != null) {
                orderService.shutdown();
                orderService = null;
            }
            if (reportService != null) {
                reportService.shutdown();
                reportService = null;
            }
        } catch (Exception e) {
            Utils.logError("Ошибка очистки ресурсов: " + e.getMessage());
        }
    }

    public boolean isConnected() {
        return isConnected.get();
    }

    public BooleanProperty isConnectedProperty() {
        return isConnected;
    }

    public List<PolymarketMarketRow> getPolymarketMarkets() {
        return polymarketMarkets == null ? List.of() : List.copyOf(polymarketMarkets);
    }

    /**
     * Полнотекстовый поиск по каталогу Polymarket (Gamma {@code /public-search}), не только топ по объёму.
     */
    public List<PolymarketMarketRow> searchPolymarketMarkets(String query) {
        GammaMarketsClient g = gammaMarketsClient;
        if (g == null) {
            return List.of();
        }
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            return List.of();
        }
        List<String> subQueries = CyrillicLatinSearchUtil.gammaDistinctQueries(q);
        if (subQueries.isEmpty()) {
            return List.of();
        }
        LinkedHashMap<String, PolymarketMarketRow> bySlug = new LinkedHashMap<>();
        for (String sub : subQueries) {
            try {
                for (PolymarketMarketRow row : g.searchPublic(sub, 50)) {
                    bySlug.putIfAbsent(row.getSlug(), row);
                }
            } catch (Exception e) {
                Utils.logError("Gamma public-search q=\"" + sub + "\": " + e.getMessage());
            }
        }
        return new ArrayList<>(bySlug.values());
    }

    public Symbol resolveSymbol(GridBotDb bot) {
        if (bot != null && bot.isPolymarket()) {
            return PolymarketSymbolFactory.forTickSize(bot.getClobTickSize());
        }
        throw new IllegalStateException("Символ доступен только для ботов Polymarket");
    }

    public GridBotService getGridBotService() {
        return gridBotService;
    }

    public OrderService getOrderService() {
        return orderService;
    }

    public OrderService.CollateralBalanceUsdc getLastCollateralBalanceUsdc() {
        return lastCollateralBalanceUsdc;
    }

    public String getLastFunderAddressUsed() {
        return lastFunderAddressUsed;
    }

    public String getLastCollateralTokenAddress() {
        return lastCollateralTokenAddress;
    }

    public String getLastExchangeV1Address() {
        return lastExchangeV1Address;
    }

    public String getLastExchangeV2Address() {
        return lastExchangeV2Address;
    }

    public String getLastProxyWalletAddress() {
        return lastProxyWalletAddress;
    }

    public String getLastSignerAddress() {
        return lastSignerAddress;
    }

    public Double getLastSignerCollateralWalletBalance() {
        return lastSignerCollateralWalletBalance;
    }

    public Double getLastProxyCollateralWalletBalance() {
        return lastProxyCollateralWalletBalance;
    }

    public Double getLastCollateralWalletBalance() {
        return lastCollateralWalletBalance;
    }

    public Double getLastCollateralWalletAllowanceToExchangeV2() {
        return lastCollateralWalletAllowanceToExchangeV2;
    }

    public Double getLastCollateralWalletAllowanceToExchangeV1() {
        return lastCollateralWalletAllowanceToExchangeV1;
    }

    public String getLastCollateralWalletAllowanceRawToExchangeV2() {
        return lastCollateralWalletAllowanceRawToExchangeV2;
    }

    private static String formatAllowanceHuman(String allowanceRaw, double allowanceTokens) {
        if (allowanceRaw != null) {
            String t = allowanceRaw.trim();
            // max uint256 has 78 digits; show as MAX to avoid spam
            if (t.length() >= 40) {
                return "MAX";
            }
        }
        if (Double.isFinite(allowanceTokens)) {
            if (allowanceTokens >= 1_000_000_000d) {
                return ">=1e9";
            }
            return String.format(java.util.Locale.US, "%.4f", allowanceTokens);
        }
        return "—";
    }

    public TradeService getTradeService() {
        return tradeService;
    }

    public AppConfigurationServiceModule getAppConfigurationService() {
        return appConfigurationService;
    }

    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    @Override
    public void shutdown() throws Exception {
        Utils.log("Завершение ConnectionManager...");
        disconnectFromPolymarket();
        super.shutdown();
    }
}
