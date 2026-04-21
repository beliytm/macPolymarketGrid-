//src/main/java/com/alex/andreiev/bn/gridbot/modules/ExceptionHandlerModule.java
package modules;

import org.apache.logging.log4j.Logger;

public class ExceptionHandlerModule {
    public static void handleExceptionWithReThrown(Logger logger, Throwable exception, String message) {
        logger.error(String.format("%s: %s", message, exception.toString()));
        throw new RuntimeException(exception);
    }

    public static void handleException(Logger logger, Throwable exception, String message) {
        logger.error(String.format("%s: %s", message, exception.toString()));
    }
}