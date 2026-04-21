//src/main/java/com/alex/andreiev/bn/gridbot/core/Core.java
// 📌 Ядро системы - автоматически загружает и управляет всеми модулями
package com.alex.andreiev.bn.gridbot.core;

import java.io.File;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Ядро системы для автоматической загрузки и управления модулями
 * Неизменяемо - вся бизнес-логика реализуется в модулях
 */
public class Core {
    
    private static Core instance;
    private final Map<String, BaseModule> loadedModules;
    private final Map<String, Object> globalContext;
    private boolean isInitialized = false;
    
    private Core() {
        this.loadedModules = new ConcurrentHashMap<>();
        this.globalContext = new ConcurrentHashMap<>();
    }
    
    /**
     * Получить экземпляр ядра (Singleton)
     */
    public static synchronized Core getInstance() {
        if (instance == null) {
            instance = new Core();
        }
        return instance;
    }
    
    /**
     * Инициализация ядра и автоматическая загрузка всех модулей
     */
    public void initialize() throws Exception {
        if (isInitialized) {
            Utils.log("Core уже инициализировано");
            return;
        }
        
        Utils.log("Запуск инициализации Core...");
        
        // Регистрация готовых модулей через фабрику
        registerModulesFromFactory();
        
        // Сортировка модулей по зависимостям и приоритету
        List<BaseModule> sortedModules = sortModulesByDependencies();
        
        // Инициализация модулей в правильном порядке
        for (BaseModule module : sortedModules) {
            try {
                Utils.log("Инициализация модуля: " + module.getModuleName());
                module.initialize();
                Utils.log("Модуль " + module.getModuleName() + " успешно инициализирован");
            } catch (Exception e) {
                Utils.logError("Ошибка инициализации модуля " + module.getModuleName() + ": " + e.getMessage());
                throw e;
            }
        }
        
        isInitialized = true;
        Utils.log("Core успешно инициализировано. Загружено модулей: " + loadedModules.size());
    }
    
    /**
     * Регистрация модулей через фабрику
     */
    private void registerModulesFromFactory() {
        try {
            List<BaseModule> modules = ModuleFactory.createAllModules();
            for (BaseModule module : modules) {
                loadedModules.put(module.getModuleName(), module);
                Utils.log("Зарегистрирован модуль: " + module.getModuleName());
            }
            Utils.log("Всего зарегистрировано модулей через фабрику: " + modules.size());
        } catch (Exception e) {
            Utils.logError("Ошибка регистрации модулей через фабрику: " + e.getMessage());
            throw new RuntimeException("Failed to register modules from factory", e);
        }
    }
    
    /**
     * Автоматическое обнаружение модулей в пакете
     */
    private void loadModulesFromPackage(String packageName) throws Exception {
        String packagePath = packageName.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        
        // Получаем URL ресурсов пакета
        Enumeration<URL> resources = classLoader.getResources(packagePath);
        
        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            File directory = new File(resource.getFile());
            
            if (directory.exists() && directory.isDirectory()) {
                loadModulesFromDirectory(directory, packageName);
            }
        }
    }
    
    /**
     * Загрузка модулей из директории
     */
    private void loadModulesFromDirectory(File directory, String packageName) throws Exception {
        File[] files = directory.listFiles();
        if (files == null) return;
        
        for (File file : files) {
            if (file.isDirectory()) {
                // Рекурсивный поиск в поддиректориях
                loadModulesFromDirectory(file, packageName + "." + file.getName());
            } else if (file.getName().endsWith(".class")) {
                String className = file.getName().substring(0, file.getName().length() - 6);
                loadModuleClass(packageName + "." + className);
            }
        }
    }
    
    /**
     * Загрузка конкретного класса модуля
     */
    private void loadModuleClass(String className) {
        try {
            Class<?> clazz = Class.forName(className);
            
            // Проверяем, что класс наследует BaseModule и не является абстрактным
            if (BaseModule.class.isAssignableFrom(clazz) && 
                !Modifier.isAbstract(clazz.getModifiers()) &&
                !clazz.equals(BaseModule.class)) {
                
                // Создаем экземпляр модуля
                BaseModule module = (BaseModule) clazz.getDeclaredConstructor().newInstance();
                loadedModules.put(module.getModuleName(), module);
                Utils.log("Обнаружен модуль: " + module.getModuleName());
            }
        } catch (Exception e) {
            Utils.logError("Ошибка загрузки класса " + className + ": " + e.getMessage());
        }
    }
    
    /**
     * Сортировка модулей по зависимостям и приоритету
     */
    private List<BaseModule> sortModulesByDependencies() {
        List<BaseModule> result = new ArrayList<>();
        Set<String> processed = new HashSet<>();
        
        // Сначала сортируем по приоритету
        List<BaseModule> modulesByPriority = loadedModules.values().stream()
            .sorted(Comparator.comparingInt(BaseModule::getLoadPriority))
            .collect(Collectors.toList());
        
        // Затем учитываем зависимости
        for (BaseModule module : modulesByPriority) {
            addModuleWithDependencies(module, result, processed);
        }
        
        return result;
    }
    
    /**
     * Рекурсивное добавление модуля с учетом зависимостей
     */
    private void addModuleWithDependencies(BaseModule module, List<BaseModule> result, Set<String> processed) {
        if (processed.contains(module.getModuleName())) {
            return;
        }
        
        // Сначала добавляем зависимости
        for (String dependency : module.getDependencies()) {
            BaseModule depModule = loadedModules.get(dependency);
            if (depModule != null) {
                addModuleWithDependencies(depModule, result, processed);
            } else {
                Utils.logError("Модуль " + module.getModuleName() + " зависит от несуществующего модуля: " + dependency);
            }
        }
        
        // Затем добавляем сам модуль
        result.add(module);
        processed.add(module.getModuleName());
    }
    
    /**
     * Получить модуль по имени
     */
    @SuppressWarnings("unchecked")
    public <T extends BaseModule> T getModule(String moduleName) {
        return (T) loadedModules.get(moduleName);
    }
    
    /**
     * Получить модуль по типу
     */
    @SuppressWarnings("unchecked")
    public <T extends BaseModule> T getModule(Class<T> moduleClass) {
        return (T) loadedModules.values().stream()
            .filter(moduleClass::isInstance)
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Проверить, загружен ли модуль
     */
    public boolean isModuleLoaded(String moduleName) {
        return loadedModules.containsKey(moduleName) && loadedModules.get(moduleName).isReady();
    }
    
    /**
     * Получить список всех загруженных модулей
     */
    public Map<String, BaseModule> getAllModules() {
        return new HashMap<>(loadedModules);
    }
    
    /**
     * Установить глобальный контекст
     */
    public void setGlobalContext(String key, Object value) {
        globalContext.put(key, value);
    }
    
    /**
     * Получить значение из глобального контекста
     */
    @SuppressWarnings("unchecked")
    public <T> T getGlobalContext(String key, T defaultValue) {
        return (T) globalContext.getOrDefault(key, defaultValue);
    }
    
    /**
     * Завершение работы ядра и всех модулей
     */
    public void shutdown() {
        Utils.log("Завершение работы Core...");
        
        // Завершаем модули в обратном порядке
        List<BaseModule> modules = new ArrayList<>(loadedModules.values());
        Collections.reverse(modules);
        
        for (BaseModule module : modules) {
            try {
                Utils.log("Завершение работы модуля: " + module.getModuleName());
                module.shutdown();
            } catch (Exception e) {
                Utils.logError("Ошибка завершения модуля " + module.getModuleName() + ": " + e.getMessage());
            }
        }
        
        loadedModules.clear();
        globalContext.clear();
        isInitialized = false;
        Utils.log("Core завершило работу");
    }
    
    /**
     * Проверка готовности ядра
     */
    public boolean isReady() {
        return isInitialized;
    }
}