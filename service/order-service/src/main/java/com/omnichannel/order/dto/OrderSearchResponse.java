package com.omnichannel.order.dto;

import com.omnichannel.order.document.OrderSearchDocument;
import com.omnichannel.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderSearchResponse(
        String orderNumber,
        OrderStatus status,
        BigDecimal totalAmount,
        boolean cancellationRequested,
        List<String> productCodes,
        Instant createdAt,
        Instant updatedAt
) {

    public static OrderSearchResponse from(OrderSearchDocument document) {
        return new OrderSearchResponse(
                document.getOrderNumber(),
                document.getStatus(),
                document.getTotalAmount(),
                document.isCancellationRequested(),
                document.getProductCodes(),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }
}
