package com.omnichannel.stock.dto;

public record StockAvailabilityItemResponse(
        String productCode,
        Integer requestedQuantity,
        Integer availableQuantity,
        boolean available,
        StockAvailabilityFailureReason reason
) {
}
