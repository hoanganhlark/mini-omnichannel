package com.omnichannel.stock.exception;

public class ProductStockNotFoundException extends RuntimeException {

    public ProductStockNotFoundException(String productCode) {
        super("Product stock not found for product code " + productCode);
    }
}
