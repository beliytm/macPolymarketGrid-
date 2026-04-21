//src/main/java/com/alex/andreiev/bn/gridbot/modules/CommonUtilsModule.java
package modules;

import javafx.scene.control.TextFormatter;
import lombok.extern.log4j.Log4j2;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Log4j2
public class CommonUtilsModule {

    public static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    public static TextFormatter<String> getOnlyDigitsTextFormatter() {
        return new TextFormatter<>(c -> c.getControlNewText().matches("\\d*") ? c : null);
    }

    public static TextFormatter<String> getOnlyFloatsTextFormatter() {
        return new TextFormatter<>(c -> c.getControlNewText().isEmpty() ||
            c.getControlNewText().matches("\\d+\\.?\\d*") ? c : null);
    }

    public static <T> T runWithRetry(Supplier<T> action, String actionName) throws InterruptedException {
        var maxRetries = 3;
        int retries = 1;
        while (retries <= maxRetries) {
            try {
                return action.get();
            } catch (Exception e) {
                if (retries == maxRetries) {
                    throw e;
                }
                retries++;
                log.error(actionName + ": Retrying after exception: " + e.getMessage());
                Thread.sleep(150);
            }
        }
        return null;
    }

    public static void runWithRetryV(Consumer<Void> action, String actionName) throws InterruptedException {
        var maxRetries = 3;
        int retries = 1;
        while (retries <= maxRetries) {
            try {
                action.accept(null);
                return;
            } catch (Exception e) {
                if (retries == maxRetries) {
                    throw e;
                }
                retries++;
                log.error(actionName + ": Retrying after exception: " + e.getMessage());
                Thread.sleep(150);
            }
        }
    }
}