//src/main/java/com/alex/andreiev/bn/gridbot/core/ModuleAdapter.java
// 📌 Адаптер для интеграции существующих модулей с новой архитектурой
package com.alex.andreiev.bn.gridbot.core;

/**
 * Адаптер для интеграции существующих статических модулей с новой архитектурой
 * Позволяет использовать готовые модули без переписывания
 */
public class ModuleAdapter extends BaseModule {
    
    private final Runnable initializeAction;
    private final Runnable shutdownAction;
    private final String[] dependencies;
    private final int priority;
    
    public ModuleAdapter(String moduleName, 
                        Runnable initializeAction, 
                        Runnable shutdownAction,
                        String[] dependencies,
                        int priority) {
        super(moduleName);
        this.initializeAction = initializeAction;
        this.shutdownAction = shutdownAction;
        this.dependencies = dependencies != null ? dependencies : new String[0];
        this.priority = priority;
    }
    
    public ModuleAdapter(String moduleName, Runnable initializeAction) {
        this(moduleName, initializeAction, null, null, 100);
    }
    
    @Override
    public void initialize() throws Exception {
        if (initializeAction != null) {
            try {
                Utils.log("Выполняется инициализация адаптированного модуля: " + getModuleName());
                initializeAction.run();
                isInitialized = true;
                Utils.log("Адаптированный модуль успешно инициализирован: " + getModuleName());
            } catch (Exception e) {
                Utils.logError("Ошибка инициализации адаптированного модуля " + getModuleName() + ": " + e.getMessage());
                throw e;
            }
        } else {
            isInitialized = true;
        }
    }
    
    @Override
    public void shutdown() throws Exception {
        if (shutdownAction != null) {
            try {
                Utils.log("Завершение работы адаптированного модуля: " + getModuleName());
                shutdownAction.run();
            } catch (Exception e) {
                Utils.logError("Ошибка завершения адаптированного модуля " + getModuleName() + ": " + e.getMessage());
            }
        }
        super.shutdown();
    }
    
    @Override
    public String[] getDependencies() {
        return dependencies;
    }
    
    @Override
    public int getLoadPriority() {
        return priority;
    }
}