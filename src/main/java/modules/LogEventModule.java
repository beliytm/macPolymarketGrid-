//src/main/java/com/alex/andreiev/bn/gridbot/modules/LogEventModule.java
package modules;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class LogEventModule {
    private LogType type;
    private String message;

    public enum LogType {
        INFO,
        WARN,
        ERROR
    }
}