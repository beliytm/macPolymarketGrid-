//src/main/java/com/alex/andreiev/bn/gridbot/modules/AppConfigurationServiceModule.java
package modules;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import modules.ModelDbModule.ApplicationProp;

import lombok.extern.log4j.Log4j2;

/**
 * Модуль сервиса конфигурации приложения
 */
@Log4j2
public class AppConfigurationServiceModule {
    private static final String POLY_FUNDER = "poly_funder_address";
    private static final String POLY_PRIVATE_KEY = "poly_private_key";
    private static final String POLY_SIGNATURE_TYPE = "poly_signature_type";
    private static final String BOT_PRICE_CHECK_TIMEOUT = "bot_price_check_timeout";
    private static final String ORDER_STATUS_CHECK_TIMEOUT = "order_status_check_timeout";
    private static final String GRID_MULTIPLIER = "grid_multiplier";
    private static final String TELEGRAM_BOT_TOKEN = "telegram_bot_token";
    private static final String TELEGRAM_CHAT_ID = "telegram_chat_id";

    private final AppPropertyRepositoryModule appConfigurationRepository;
    private Map<String, ApplicationProp> propertyMap;

    public AppConfigurationServiceModule(AppPropertyRepositoryModule appConfigurationRepository) {
        this.appConfigurationRepository = appConfigurationRepository;
        loadProperties();
        setDefaultValues();
    }

    private void setDefaultValues() {
        if (!propertyMap.containsKey(BOT_PRICE_CHECK_TIMEOUT)) {
            saveProperty(BOT_PRICE_CHECK_TIMEOUT, 4500);
        }
        if (!propertyMap.containsKey(ORDER_STATUS_CHECK_TIMEOUT)) {
            saveProperty(ORDER_STATUS_CHECK_TIMEOUT, 4500);
        }
        if (!propertyMap.containsKey(GRID_MULTIPLIER)) {
            saveProperty(GRID_MULTIPLIER, 1.035);
        }
    }

    public String getPolymarketFunderAddress() {
        var prop = propertyMap.get(POLY_FUNDER);
        return prop != null ? prop.getValue() : null;
    }

    public void setPolymarketFunderAddress(String value) {
        saveProperty(POLY_FUNDER, value == null ? "" : value);
    }

    public String getPolymarketPrivateKey() {
        var prop = propertyMap.get(POLY_PRIVATE_KEY);
        return prop != null ? prop.getValue() : null;
    }

    public void setPolymarketPrivateKey(String value) {
        saveProperty(POLY_PRIVATE_KEY, value == null ? "" : value);
    }

    public int getPolymarketSignatureType() {
        var prop = propertyMap.get(POLY_SIGNATURE_TYPE);
        if (prop == null) {
            return 2;
        }
        try {
            return Integer.parseInt(prop.getValue().trim());
        } catch (NumberFormatException e) {
            return 2;
        }
    }

    public void setPolymarketSignatureType(int value) {
        if (value < 0 || value > 3) {
            throw new RuntimeException("Polymarket signature type must be 0 (EOA), 1 (POLY_PROXY), 2 (GNOSIS_SAFE), or 3");
        }
        saveProperty(POLY_SIGNATURE_TYPE, value);
    }

    public Integer getBotPriceCheckTimeout() {
        var prop = propertyMap.get(BOT_PRICE_CHECK_TIMEOUT);
        return prop != null ? Integer.parseInt(prop.getValue()) : 1000;
    }

    public void setBotPriceCheckTimeout(int value) {
        if (value < 500) {
            throw new RuntimeException("Bot price check timeout cannot be less than 500ms");
        }
        saveProperty(BOT_PRICE_CHECK_TIMEOUT, value);
    }

    public Integer getOrderStatusCheckTimeout() {
        var prop = propertyMap.get(ORDER_STATUS_CHECK_TIMEOUT);
        return prop != null ? Integer.parseInt(prop.getValue()) : 1000;
    }

    public void setOrderStatusCheckTimeout(int value) {
        if (value < 500) {
            throw new RuntimeException("Order status check timeout cannot be less than 500ms");
        }
        saveProperty(ORDER_STATUS_CHECK_TIMEOUT, value);
    }

    public String getTelegramBotToken() {
        var prop = propertyMap.get(TELEGRAM_BOT_TOKEN);
        return prop != null ? prop.getValue() : null;
    }

    public void setTelegramBotToken(String value) {
        saveProperty(TELEGRAM_BOT_TOKEN, value);
    }

    public String getTelegramChatId() {
        var prop = propertyMap.get(TELEGRAM_CHAT_ID);
        return prop != null ? prop.getValue() : null;
    }

    public void setTelegramChatId(String value) {
        saveProperty(TELEGRAM_CHAT_ID, value);
    }

    public Double getGridMultiplier() {
        var prop = propertyMap.get(GRID_MULTIPLIER);
        return prop != null ? Double.parseDouble(prop.getValue()) : 1.035;
    }

    public void setGridMultiplier(double value) {
        if (value <= 1.0) {
            throw new RuntimeException("Grid multiplier must be greater than 1.0");
        }
        if (value >= 1.6) {
            throw new RuntimeException("Grid multiplier must be less than 1.6");
        }
        saveProperty(GRID_MULTIPLIER, value);
    }

    private void loadProperties() {
        propertyMap = appConfigurationRepository.findAllConfigurationItems().stream()
            .collect(Collectors.toMap(ApplicationProp::getPropertyName, Function.identity()));
    }


    private void saveProperty(String propName, Object value) {
        var prop = propertyMap.get(propName);

        if (prop == null) {
            prop = ApplicationProp.builder()
                .propertyName(propName)
                .value(value.toString())
                .build();
            prop = appConfigurationRepository.saveProperty(prop);
            propertyMap.put(propName, prop);
        }
        else {
            if (!prop.getValue().equals(value.toString())) {
                prop.setValue(value.toString());
                appConfigurationRepository.saveProperty(prop);
            }
        }
    }
}