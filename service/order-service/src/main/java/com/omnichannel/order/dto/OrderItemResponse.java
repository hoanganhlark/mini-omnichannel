package com.omnichannel.order.dto;

import com.omnichannel.order.entity.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(
        String productCode,
        Integer quantity,
        BigDecimal unitPrice
) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getProductCode(),
                item.getQuantity(),
                item.getUnitPrice()
        );
    }
}
