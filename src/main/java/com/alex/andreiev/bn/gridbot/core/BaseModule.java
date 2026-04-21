//src/main/java/com/alex/andreiev/bn/gridbot/core/BaseModule.java
// 📌 Базовый модуль архитектуры - все модули должны наследовать этот класс
package com.alex.andreiev.bn.gridbot.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Базовый класс для всех модулей системы
 * Обеспечивает единый интерфейс для управления модулями
 */
public abstract class BaseModule {
    
    protected final String moduleName;
    protected final Map<String, Object> moduleConfig;
    protected boolean isInitialized = false;
    
    public BaseModule(String moduleName) {
        this.moduleName = moduleName;
        this.moduleConfig = new ConcurrentHashMap<>();
    }
    
    /**
     * Инициализация модуля
     * Должна быть переопределена в каждом модуле
     */
    public abstract void initialize() throws Exception;
    
    /**
     * Завершение работы модуля
     * Должна быть переопределена в каждом модуле при необходимости
     */
    public void shutdown() throws Exception {
        isInitialized = false;
    }
    
    /**
     * Проверка готовности модуля к работе
     */
    public boolean isReady() {
        return isInitialized;
    }
    
    /**
     * Получить имя модуля
     */
    public String getModuleName() {
        return moduleName;
    }
    
    /**
     * Установить параметр конфигурации
     */
    public void setConfig(String key, Object value) {
        moduleConfig.put(key, value);
    }
    
    /**
     * Получить параметр конфигурации
     */
    @SuppressWarnings("unchecked")
    public <T> T getConfig(String key, T defaultValue) {
        return (T) moduleConfig.getOrDefault(key, defaultValue);
    }
    
    /**
     * Приоритет загрузки модуля (чем меньше число, тем выше приоритет)
     * По умолчанию 100, можно переопределить в модулях
     */
    public int getLoadPriority() {
        return 100;
    }
    
    /**
     * Зависимости модуля - список имен модулей, которые должны быть загружены первыми
     */
    public String[] getDependencies() {
        return new String[0];
    }
}