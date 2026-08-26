package com.omnichannel.order.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockAvailabilityItemRequest(
        @NotBlank String productCode,
        @NotNull @Positive Integer quantity
) {
}
