package com.omnichannel.order.client.dto;

import java.util.List;

public record StockAvailabilityResponse(
        boolean available,
        List<StockAvailabilityItemResponse> items
) {
}
