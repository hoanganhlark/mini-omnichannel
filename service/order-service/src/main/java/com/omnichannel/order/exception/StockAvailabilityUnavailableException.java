package com.omnichannel.order.exception;

public class StockAvailabilityUnavailableException extends RuntimeException {

    public StockAvailabilityUnavailableException(Throwable cause) {
        super("Stock availability check is unavailable", cause);
    }
}
