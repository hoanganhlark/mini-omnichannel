package com.omnichannel.stock.dto;

import com.omnichannel.stock.entity.ProductStock;

public record StockResponse(
        String productCode,
        String productName,
        Integer availableQuantity
) {

    public static StockResponse from(ProductStock stock) {
        return new StockResponse(
                stock.getProductCode(),
                stock.getProductName(),
                stock.getAvailableQuantity()
        );
    }
}
