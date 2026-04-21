//src/main/java/com/alex/andreiev/bn/gridbot/modules/SymbolFilterNotFoundExceptionModule.java
package modules;

import modules.FilterModule.FilterType;

/**
 * Исключение, выбрасываемое когда фильтр символа не найден
 */
public class SymbolFilterNotFoundExceptionModule extends RuntimeException {
    public SymbolFilterNotFoundExceptionModule(FilterType filterType) {
        super(String.format("Symbol filter for %s is not found", filterType.name()));
    }
}