//src/main/java/com/alex/andreiev/bn/gridbot/core/ModuleFactory.java
// 📌 Обновленная фабрика для регистрации ВСЕХ существующих модулей
package com.alex.andreiev.bn.gridbot.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Фабрика для создания адаптеров ВСЕХ существующих модулей
 * Регистрирует все готовые модули в системе
 */
public class ModuleFactory {
    
public static List<BaseModule> createAllModules() {
        List<BaseModule> modules = new ArrayList<>();
        
        // === УТИЛИТЫ И ОСНОВА (приоритет 10-40) ===
        
        // Common Utils Module - базовые утилиты
        modules.add(new ModuleAdapter(
            "CommonUtils",
            () -> {
                // modules.CommonUtilsModule уже готов к использованию
                Utils.log("CommonUtils Module инициализирован");
            },
            null,
            new String[]{},
            10
        ));
        
        // Math Utils Module
        modules.add(new ModuleAdapter(
            "MathUtils",
            () -> {
                // modules.MathUtilsModule уже готов к использованию
                Utils.log("MathUtils Module инициализирован");
            },
            null,
            new String[]{"CommonUtils"},
            15
        ));
        
        // Parse Exception Module
        modules.add(new ModuleAdapter(
            "ParseException",
            () -> {
                // modules.ParseExceptionModule уже готов
                Utils.log("ParseException Module инициализирован");
            },
            null,
            new String[]{},
            20
        ));
        
        // Database Models Module
        modules.add(new ModuleAdapter(
            "ModelDb",
            () -> {
                // modules.ModelDbModule уже готов
                Utils.log("ModelDb Module инициализирован");
            },
            null,
            new String[]{},
            25
        ));
        
        // Hibernate Configuration Module
        modules.add(new ModuleAdapter(
            "HibernateConfiguration",
            () -> {
                // modules.HibernateConfigurationModule будет использоваться при создании БД
                Utils.log("HibernateConfiguration Module инициализирован");
            },
            null,
            new String[]{"ModelDb"},
            30
        ));
        
        // App Configuration Service Module
        modules.add(new ModuleAdapter(
            "AppConfigurationService",
            () -> {
                // modules.AppConfigurationServiceModule готов
                Utils.log("AppConfigurationService Module инициализирован");
            },
            null,
            new String[]{"HibernateConfiguration"},
            35
        ));
        
        // === ТОРГОВЫЕ И API МОДУЛИ (приоритет 40-60) ===
        
        // Filter Module
        modules.add(new ModuleAdapter(
            "Filter",
            () -> {
                // modules.FilterModule уже готов
                Utils.log("Filter Module инициализирован");
            },
            null,
            new String[]{},
            40
        ));
        
        // Symbol Module
        modules.add(new ModuleAdapter(
            "Symbol",
            () -> {
                // modules.SymbolModule уже готов
                Utils.log("Symbol Module инициализирован");
            },
            null,
            new String[]{"Filter"},
            45
        ));
        
        // Trade Module
        modules.add(new ModuleAdapter(
            "Trade",
            () -> {
                // modules.TradeModule уже готов
                Utils.log("Trade Module инициализирован");
            },
            null,
            new String[]{"Symbol"},
            50
        ));
        
        // Exchange Info Module
        modules.add(new ModuleAdapter(
            "ExchangeInfo",
            () -> {
                // modules.ExchangeInfoModule уже готов
                Utils.log("ExchangeInfo Module инициализирован");
            },
            null,
            new String[]{"Symbol"},
            55
        ));
        
        // Polymarket / keys (настройки в AppConfigurationService)
        modules.add(new ModuleAdapter(
            "PolymarketConfiguration",
            () -> Utils.log("PolymarketConfiguration Module инициализирован"),
            null,
            new String[]{"AppConfigurationService"},
            60
        ));
        
        // === ТОРГОВЫЕ УТИЛИТЫ (приоритет 65-75) ===
        
        // Trading Utils Module
        modules.add(new ModuleAdapter(
            "TradingUtils",
            () -> {
                // modules.TradingUtilsModule уже готов
                Utils.log("TradingUtils Module инициализирован");
            },
            null,
            new String[]{"MathUtils", "Symbol", "Trade"},
            65
        ));
        
        // Grid Level Module
        modules.add(new ModuleAdapter(
            "GridLevel",
            () -> {
                // modules.GridLevelModule уже готов
                Utils.log("GridLevel Module инициализирован");
            },
            null,
            new String[]{"MathUtils"},
            70
        ));
        
        // === UI И КОМПОНЕНТЫ (приоритет 75-85) ===
        
        // View Module
        modules.add(new ModuleAdapter(
            "View",
            () -> {
                // modules.ViewModule уже готов
                Utils.log("View Module инициализирован");
            },
            null,
            new String[]{"Trade", "ModelDb"},
            75
        ));
        
        // Component Utils Module
        modules.add(new ModuleAdapter(
            "ComponentUtils",
            () -> {
                // modules.ComponentUtilsModule уже готов
                Utils.log("ComponentUtils Module инициализирован");
            },
            null,
            new String[]{"TradingUtils", "GridLevel", "ParseException"},
            80
        ));
        
        // Binding Utils Module
        modules.add(new ModuleAdapter(
            "BindingUtils",
            () -> {
                // modules.BindingUtilsModule уже готов
                Utils.log("BindingUtils Module инициализирован");
            },
            null,
            new String[]{"View", "CommonUtils", "MathUtils"},
            85
        ));
        
        // === ГРАФИКА И ВИЗУАЛИЗАЦИЯ (приоритет 85-90) ===
        
        // Grid Chart Module
        modules.add(new ModuleAdapter(
            "GridChart",
            () -> {
                // modules.GridChartModule уже готов
                Utils.log("GridChart Module инициализирован");
            },
            null,
            new String[]{"GridLevel", "ComponentUtils"},
            87
        ));
        
        // Window Controls Module
        modules.add(new ModuleAdapter(
            "WindowControls",
            () -> {
                // modules.WindowControlsModule уже готов
                Utils.log("WindowControls Module инициализирован");
            },
            null,
            new String[]{},
            88
        ));
        
        // Styles Module
        modules.add(new ModuleAdapter(
            "Styles",
            () -> {
                // modules.StylesModule уже готов
                Utils.log("Styles Module инициализирован");
            },
            null,
            new String[]{},
            89
        ));
        
        // Trade Grid Module
        modules.add(new ModuleAdapter(
            "TradeGrid",
            () -> {
                // modules.TradeGridModule уже готов
                Utils.log("TradeGrid Module инициализирован");
            },
            null,
            new String[]{"View", "CommonUtils", "MathUtils"},
            90
        ));
        
        // === БИЗНЕС-ЛОГИКА (приоритет 90-95) ===
        
        // Model Mapper Module
        modules.add(new ModuleAdapter(
            "ModelMapper",
            () -> {
                // modules.ModelMapperModule уже готов
                Utils.log("ModelMapper Module инициализирован");
            },
            null,
            new String[]{"Trade", "ModelDb", "View"},
            92
        ));
        
        // Events Module
        modules.add(new ModuleAdapter(
            "Events",
            () -> {
                // modules.EventsModule уже готов
                Utils.log("Events Module инициализирован");
            },
            null,
            new String[]{"ModelDb"},
            95
        ));
        
        // === СИСТЕМНЫЕ МОДУЛИ (приоритет 95-100) ===
        
        // Notification Module
        modules.add(new ModuleAdapter(
            "Notification",
            () -> {
                // modules.NotificationModule уже готов
                Utils.log("Notification Module инициализирован");
            },
            null,
            new String[]{},
            97
        ));
        
        // Report Service Module
        modules.add(new ModuleAdapter(
            "ReportService",
            () -> {
                // modules.ReportServiceModule будет инициализирован при необходимости
                Utils.log("ReportService Module инициализирован");
            },
            () -> {
                // Завершение работы сервиса отчетов если он был запущен
                Utils.log("ReportService Module завершен");
            },
            new String[]{"ModelDb", "Notification"},
            100
        ));
        
        // === ГЛАВНЫЙ МОДУЛЬ ПРИЛОЖЕНИЯ (приоритет 150) ===
        
        // Application Controller Module - главная логика приложения
        modules.add(new ModuleAdapter(
            "ApplicationController",
            () -> {
                // Создаем экземпляр ApplicationControllerModule
                try {
                    modules.ApplicationControllerModule appController = new modules.ApplicationControllerModule();
                    appController.initialize();
                    Utils.log("ApplicationController Module инициализирован");
                } catch (Exception e) {
                    Utils.logError("Ошибка инициализации ApplicationController: " + e.getMessage());
                    throw new RuntimeException(e);
                }
            },
            () -> {
                Utils.log("ApplicationController Module завершен");
            },
            new String[]{"Notification", "ModelMapper", "Events", "AppConfigurationService"},
            150
        ));
        
        // JavaFX Manager Module - управление UI
        modules.add(new ModuleAdapter(
            "JavaFXManager",
            () -> {
                // Создаем экземпляр JavaFXManagerModule
                try {
                    modules.JavaFXManagerModule javaFXManager = new modules.JavaFXManagerModule();
                    javaFXManager.initialize();
                    Utils.log("JavaFXManager Module инициализирован");
                } catch (Exception e) {
                    Utils.logError("Ошибка инициализации JavaFXManager: " + e.getMessage());
                    throw new RuntimeException(e);
                }
            },
            () -> {
                Utils.log("JavaFXManager Module завершен");
            },
            new String[]{"ApplicationController"},
            160
        ));
        
        return modules;
    }


}