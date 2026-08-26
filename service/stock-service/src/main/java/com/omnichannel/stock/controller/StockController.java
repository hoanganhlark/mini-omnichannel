package com.omnichannel.stock.controller;

import com.omnichannel.stock.dto.CreateStockRequest;
import com.omnichannel.stock.dto.StockAvailabilityRequest;
import com.omnichannel.stock.dto.StockAvailabilityResponse;
import com.omnichannel.stock.dto.StockResponse;
import com.omnichannel.stock.dto.StockQuantityRequest;
import com.omnichannel.stock.service.StockService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping
    ResponseEntity<StockResponse> create(@Valid @RequestBody CreateStockRequest request) {
        StockResponse response = stockService.create(request);
        return ResponseEntity
                .created(URI.create("/api/stocks/" + response.productCode()))
                .body(response);
    }

    @GetMapping("/{productCode}")
    ResponseEntity<StockResponse> getByProductCode(@PathVariable String productCode) {
        return ResponseEntity.ok(stockService.getByProductCode(productCode));
    }

    @PostMapping("/availability")
    ResponseEntity<StockAvailabilityResponse> checkAvailability(
            @Valid @RequestBody StockAvailabilityRequest request
    ) {
        return ResponseEntity.ok(stockService.checkAvailability(request));
    }

    @PostMapping("/{productCode}/reserve")
    ResponseEntity<StockResponse> reserve(
            @PathVariable String productCode,
            @Valid @RequestBody StockQuantityRequest request
    ) {
        return ResponseEntity.ok(stockService.reserve(productCode, request));
    }

    @PostMapping("/{productCode}/release")
    ResponseEntity<StockResponse> release(
            @PathVariable String productCode,
            @Valid @RequestBody StockQuantityRequest request
    ) {
        return ResponseEntity.ok(stockService.release(productCode, request));
    }
}
