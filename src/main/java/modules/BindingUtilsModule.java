//src/main/java/com/alex/andreiev/bn/gridbot/modules/BindingUtilsModule.java
package modules;

import modules.ViewModule.GridBotVw;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TableColumn;
import lombok.experimental.UtilityClass;

import static modules.MathUtilsModule.getDecimal;

@UtilityClass
public class BindingUtilsModule {

    public StringBinding getRangePriceCellStringBinding(TableColumn.CellDataFeatures<GridBotVw, String> cd) {
        return Bindings.createStringBinding(() -> {
            var bot = cd.getValue();
            if (bot == null) {
                return "";
            }
            return String.format("%s-%s", getDecimal(bot.getStartPrice()).toPlainString(),
                getDecimal(bot.getEndPrice()).toPlainString());
        });
    }

    public StringBinding getRangePriceStringBinding(ObservableValue<GridBotVw> botVw) {
        return Bindings.createStringBinding(() -> {
            if (botVw.getValue() == null) {
                return "";
            }
            return String.format("%s-%s", getDecimal(botVw.getValue().getStartPrice()).toPlainString(),
                getDecimal(botVw.getValue().getEndPrice()).toPlainString());
        }, botVw);
    }

    public StringBinding getTradePairStringBinding(ObservableValue<GridBotVw> botVw) {
        return Bindings.createStringBinding(() -> {
            if (botVw.getValue() == null) {
                return "";
            }

            return botVw.getValue().getAsset() + botVw.getValue().getOperationAsset();
        }, botVw);
    }

    public StringBinding getCreationDateStringBinding(ObservableValue<GridBotVw> botVw) {
        var formatter = CommonUtilsModule.dateFormatter;
        return Bindings.createStringBinding(() -> {
            if (botVw.getValue() == null) {
                return "";
            }

            var instant = botVw.getValue().getCreationDate();
            if (instant != null) {
                return formatter.format(instant);
            }
            return "";
        }, botVw);
    }

    public StringBinding getDisablingDateStringBinding(ObservableValue<GridBotVw> botVw) {
        var formatter = CommonUtilsModule.dateFormatter;
        return Bindings.createStringBinding(() -> {
            if (botVw.getValue() == null) {
                return "";
            }

            var instant = botVw.getValue().getDisablingDate();
            if (instant != null) {
                return formatter.format(instant);
            }
            return "";
        }, botVw);
    }
}