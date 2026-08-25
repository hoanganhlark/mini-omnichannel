package com.omnichannel.order.exception;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderNumber) {
        super("Order not found for order number " + orderNumber);
    }
}
