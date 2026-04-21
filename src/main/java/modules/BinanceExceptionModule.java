//src/main/java/com/alex/andreiev/bn/gridbot/modules/BinanceExceptionModule.java
package modules;

import modules.TradeModule.OrderSide;
import modules.ModelDbModule.OrderDb;

/**
 * Модуль исключений для работы с Binance API
 */
public class BinanceExceptionModule {

    public static class ExchangeInfoNotFoundException extends RuntimeException {
        public ExchangeInfoNotFoundException(String symbol) {
            super(String.format("Exchange info for `%s` symbol is not found.", symbol));
        }
    }

    public static class IncorrectOrderSideException extends RuntimeException {
        public IncorrectOrderSideException(String msg, OrderSide orderSide) {
            super(String.format("Incorrect order side: %s. %s", orderSide.name(), msg));
        }
    }

    public static class NotEnoughBalanceException extends RuntimeException {
        public NotEnoughBalanceException(String msg) {
            super("Not enough account balance: " + msg);
        }
    }

    public static class OrderAlreadyExistsException extends RuntimeException {
        public OrderAlreadyExistsException(OrderDb orderDb) {
            super("Order already exists:" + orderDb.toString());
        }
    }

    public static class PriceTooBigException extends RuntimeException {
        public PriceTooBigException(double price, double maxPrice) {
            super(String.format("Too big price value: %f, min allowed price is %f", price, maxPrice));
        }
    }

    public static class PriceTooSmallException extends RuntimeException {
        public PriceTooSmallException(double price, double minPrice) {
            super(String.format("Too small price: %f, min allowed price is %f", price, minPrice));
        }
    }

    public static class QuantityTooBigException extends RuntimeException {
        public QuantityTooBigException(double qty, double maxQty) {
            super(String.format("Too big value of quantity: %f, min allowed quantity is %f", qty, maxQty));
        }
    }

    public static class QuantityTooSmallException extends RuntimeException {
        public QuantityTooSmallException(double qty, double minQty) {
            super(String.format("Too small value of quantity: %f, min allowed quantity is %f", qty, minQty));
        }
    }
}