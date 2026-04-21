//src/main/java/com/alex/andreiev/bn/gridbot/modules/ParseExceptionModule.java
package modules;

public class ParseExceptionModule extends RuntimeException {
    public ParseExceptionModule(String message) {
        super(message);
    }
}