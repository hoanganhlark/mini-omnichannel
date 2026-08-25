package com.omnichannel.order.event;

public final class OrderEventType {

    public static final String ORDER_CREATED = "ORDER_CREATED";
    public static final String ORDER_CONFIRMED = "ORDER_CONFIRMED";
    public static final String ORDER_REJECTED = "ORDER_REJECTED";

    private OrderEventType() {
    }
}
