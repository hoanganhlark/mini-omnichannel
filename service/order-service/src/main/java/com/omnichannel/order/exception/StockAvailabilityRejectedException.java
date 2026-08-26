package com.omnichannel.order.exception;

public class StockAvailabilityRejectedException extends RuntimeException {

    public StockAvailabilityRejectedException(String message) {
        super(message);
    }
}
