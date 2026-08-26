package com.omnichannel.order.dto;

import com.omnichannel.order.entity.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderSearchRequest(
        String keyword,
        OrderStatus status,
        String productCode,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
        BigDecimal minTotalAmount,
        BigDecimal maxTotalAmount,
        Boolean cancellationRequested,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size
) {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;

    public int pageOrDefault() {
        if (page == null) {
            return DEFAULT_PAGE;
        }

        return page;
    }

    public int sizeOrDefault() {
        if (size == null) {
            return DEFAULT_SIZE;
        }

        return size;
    }
}
