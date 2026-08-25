package com.omnichannel.stock.event;

public record OrderCreatedItem(
        String productCode,
        Integer quantity
) {
}
