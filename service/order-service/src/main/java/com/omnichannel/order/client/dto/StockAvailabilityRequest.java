package com.omnichannel.order.client.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record StockAvailabilityRequest(
        @NotEmpty List<@Valid StockAvailabilityItemRequest> items
) {
}
