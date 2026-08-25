package com.omnichannel.stock.event;

public final class OrderEventType {

    public static final String ORDER_CREATED = "ORDER_CREATED";
    public static final String ORDER_CANCELLATION_REQUESTED = "ORDER_CANCELLATION_REQUESTED";

    private OrderEventType() {
    }
}
