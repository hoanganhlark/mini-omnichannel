package com.omnichannel.order.client.dto;

public record StockAvailabilityItemResponse(
        String productCode,
        Integer requestedQuantity,
        Integer availableQuantity,
        boolean available,
        StockAvailabilityFailureReason reason
) {
}
