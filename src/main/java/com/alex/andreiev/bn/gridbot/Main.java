//src/main/java/com/alex/andreiev/bn/gridbot/Main.java
// 📌 Главный класс приложения - точка входа, неизменяемый
package com.alex.andreiev.bn.gridbot;

import com.alex.andreiev.bn.gridbot.core.Core;
import com.alex.andreiev.bn.gridbot.core.Utils;

/**
 * Главный класс приложения
 * Только точка входа - вся логика в модулях
 */
public class Main {
    
    private static Core core;
    
    public static void main(String[] args) {
        try {
            Utils.log("=== ЗАПУСК GRID BOT ПРИЛОЖЕНИЯ ===");
            
            // Получаем экземпляр ядра
            core = Core.getInstance();
            
            // Инициализируем ядро (автоматически загрузит все модули включая JavaFX)
            core.initialize();
            
            // Устанавливаем обработчик завершения работы
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                Utils.log("Получен сигнал завершения работы...");
                shutdown();
            }));
            
            Utils.log("=== ПРИЛОЖЕНИЕ УСПЕШНО ЗАПУЩЕНО ===");
            Utils.log("JavaFX UI должен быть запущен автоматически через модули");
            
        } catch (Exception e) {
            Utils.logError("Критическая ошибка при запуске приложения: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    /**
     * Корректное завершение работы приложения
     */
    public static void shutdown() {
        try {
            Utils.log("=== ЗАВЕРШЕНИЕ РАБОТЫ ПРИЛОЖЕНИЯ ===");
            
            if (core != null) {
                core.shutdown();
            }
            
            Utils.log("=== ПРИЛОЖЕНИЕ ЗАВЕРШЕНО ===");
            
        } catch (Exception e) {
            Utils.logError("Ошибка при завершении работы: " + e.getMessage());
        }
    }
    
    /**
     * Получить экземпляр ядра (для использования в других местах при необходимости)
     */
    public static Core getCore() {
        return core;
    }
}