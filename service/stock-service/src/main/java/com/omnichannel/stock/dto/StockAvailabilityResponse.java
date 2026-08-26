package com.omnichannel.stock.dto;

import java.util.List;

public record StockAvailabilityResponse(
        boolean available,
        List<StockAvailabilityItemResponse> items
) {
}
