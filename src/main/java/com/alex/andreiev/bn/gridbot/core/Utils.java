//src/main/java/com/alex/andreiev/bn/gridbot/core/Utils.java
// 📌 Утилиты ядра - только вспомогательные методы, без бизнес-логики
package com.alex.andreiev.bn.gridbot.core;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import javafx.application.Platform;

/**
 * Утилиты для ядра системы
 * Содержит только вспомогательные методы
 */
public class Utils {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    
    /**
     * Логирование информационного сообщения
     */
    public static void log(String message) {
        String timestamp = DATE_FORMATTER.format(Instant.now());
        System.out.println("[" + timestamp + "] [INFO] " + message);
    }
    
    /**
     * Логирование ошибки
     */
    public static void logError(String message) {
        String timestamp = DATE_FORMATTER.format(Instant.now());
        System.err.println("[" + timestamp + "] [ERROR] " + message);
    }
    
    /**
     * Логирование предупреждения
     */
    public static void logWarning(String message) {
        String timestamp = DATE_FORMATTER.format(Instant.now());
        System.out.println("[" + timestamp + "] [WARN] " + message);
    }
    
    /**
     * Безопасное выполнение операции с повторными попытками
     */
    public static <T> T executeWithRetry(Supplier<T> operation, int maxRetries, String operationName) {
        Exception lastException = null;
        
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                return operation.get();
            } catch (Exception e) {
                lastException = e;
                if (attempt < maxRetries) {
                    logWarning(operationName + " failed on attempt " + attempt + "/" + maxRetries + ": " + e.getMessage());
                    try {
                        Thread.sleep(100 * attempt); // Увеличиваем задержку с каждой попыткой
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Operation interrupted", ie);
                    }
                } else {
                    logError(operationName + " failed after " + maxRetries + " attempts: " + e.getMessage());
                }
            }
        }
        
        throw new RuntimeException("Operation " + operationName + " failed after " + maxRetries + " attempts", lastException);
    }
    
    /**
     * Безопасное выполнение на UI потоке JavaFX
     */
    public static void runOnUIThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
    
    /**
     * Асинхронное выполнение операции
     */
    public static <T> CompletableFuture<T> runAsync(Supplier<T> operation) {
        return CompletableFuture.supplyAsync(operation);
    }
    
    /**
     * Проверка, что строка не пуста
     */
    public static boolean isNotEmpty(String str) {
        return str != null && !str.trim().isEmpty();
    }
    
    /**
     * Безопасное получение значения с default
     */
    public static <T> T defaultIfNull(T value, T defaultValue) {
        return value != null ? value : defaultValue;
    }
    
    /**
     * Конвертация строки в число с обработкой ошибок
     */
    public static Double parseDouble(String value, Double defaultValue) {
        try {
            return isNotEmpty(value) ? Double.parseDouble(value) : defaultValue;
        } catch (NumberFormatException e) {
            logWarning("Failed to parse double value: " + value);
            return defaultValue;
        }
    }
    
    /**
     * Конвертация строки в целое число с обработкой ошибок
     */
    public static Integer parseInt(String value, Integer defaultValue) {
        try {
            return isNotEmpty(value) ? Integer.parseInt(value) : defaultValue;
        } catch (NumberFormatException e) {
            logWarning("Failed to parse integer value: " + value);
            return defaultValue;
        }
    }
    
    /**
     * Форматирование времени
     */
    public static String formatTimestamp(Instant instant) {
        return instant != null ? DATE_FORMATTER.format(instant) : "";
    }
    
    /**
     * Получение текущего timestamp в формате строки
     */
    public static String getCurrentTimestamp() {
        return DATE_FORMATTER.format(Instant.now());
    }
    
    /**
     * Пауза выполнения с обработкой прерывания
     */
    public static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Sleep interrupted", e);
        }
    }
    
    /**
     * Проверка корректности email (простая)
     */
    public static boolean isValidEmail(String email) {
        return isNotEmpty(email) && email.contains("@") && email.contains(".");
    }
    
    /**
     * Обрезка строки до максимальной длины
     */
    public static String truncate(String str, int maxLength) {
        if (str == null || str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 3) + "...";
    }
}