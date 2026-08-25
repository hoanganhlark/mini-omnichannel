package com.omnichannel.stock.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String productCode, Integer requestedQuantity, Integer availableQuantity) {
        super("Insufficient stock for product code " + productCode
                + ". requested=" + requestedQuantity
                + ", available=" + availableQuantity);
    }
}
