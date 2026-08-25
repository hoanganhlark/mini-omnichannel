package com.omnichannel.stock.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockQuantityRequest(
        @NotNull @Positive Integer quantity
) {
}
