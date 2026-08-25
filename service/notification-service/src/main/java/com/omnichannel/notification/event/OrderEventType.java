package com.omnichannel.notification.event;

public final class OrderEventType {

    public static final String ORDER_CONFIRMED = "ORDER_CONFIRMED";
    public static final String ORDER_REJECTED = "ORDER_REJECTED";
    public static final String ORDER_CANCELLED = "ORDER_CANCELLED";

    private OrderEventType() {
    }
}
