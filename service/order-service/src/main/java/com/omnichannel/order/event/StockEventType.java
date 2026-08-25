package com.omnichannel.order.event;

public final class StockEventType {

    public static final String STOCK_RESERVED = "STOCK_RESERVED";
    public static final String STOCK_RESERVATION_FAILED = "STOCK_RESERVATION_FAILED";
    public static final String STOCK_RELEASED = "STOCK_RELEASED";

    private StockEventType() {
    }
}
