//src/main/java/com/alex/andreiev/bn/gridbot/modules/ReportServiceModule.java
package modules;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class ReportServiceModule {
    private final ScheduledExecutorService executorService = Executors.newSingleThreadScheduledExecutor();
    private final ObservableList<String> uiLogs;

    public ReportServiceModule(Object gridBotRepository, 
                        Object tradeRepository,
                        Object orderRepository,
                        Object gridBotService,
                        ObservableList<String> uiLogs) {
        this.uiLogs = uiLogs;
        
        // Запускаем только очистку UI логов
        startUILogsCleanup();
    }

    private void startUILogsCleanup() {
        executorService.scheduleAtFixedRate(this::clearUILogs, 
            1, 1, TimeUnit.HOURS); // Очищаем каждый час
        log.info("UI logs cleanup service started - cleanup every hour");
    }

    private void clearUILogs() {
        try {
            if (uiLogs != null) {
                Platform.runLater(() -> {
                    int originalSize = uiLogs.size();
                    if (originalSize > 1200) {
                        int toKeep = 600;
                        var lastEntries = new java.util.ArrayList<>(uiLogs.subList(0, toKeep));
                        uiLogs.clear();
                        uiLogs.addAll(lastEntries);
                        log.info("Cleared {} UI log entries, kept last {}", originalSize - toKeep, toKeep);
                    }
                });
            }
        } catch (Exception e) {
            log.warn("UI logs cleanup failed: " + e.getMessage());
        }
    }

    public void shutdown() {
        log.info("Shutting down Report Service");
        executorService.shutdownNow();
    }
}