//src/main/java/com/alex/andreiev/bn/gridbot/modules/DBExceptionModule.java
package modules;

/**
 * Модуль исключений для работы с базой данных
 */
public class DBExceptionModule extends RuntimeException {

    public DBExceptionModule(String message, Throwable t) {
        super(message, t);
    }
}