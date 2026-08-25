package com.omnichannel.order.event;

public final class OrderEventType {

    public static final String ORDER_CREATED = "ORDER_CREATED";
    public static final String ORDER_CONFIRMED = "ORDER_CONFIRMED";
    public static final String ORDER_REJECTED = "ORDER_REJECTED";
    public static final String ORDER_CANCELLATION_REQUESTED = "ORDER_CANCELLATION_REQUESTED";
    public static final String ORDER_CANCELLED = "ORDER_CANCELLED";

    private OrderEventType() {
    }
}
