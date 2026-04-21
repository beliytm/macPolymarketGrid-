//src/main/java/com/alex/andreiev/bn/gridbot/modules/NoSymbolFoundExceptionModule.java
package modules;

/**
 * Исключение, выбрасываемое когда торговый символ не найден
 */
public class NoSymbolFoundExceptionModule extends RuntimeException {
    public NoSymbolFoundExceptionModule(String symbol) {
        super("No trade symbol found: " + symbol);
    }
}