package com.omnichannel.order.service;

import com.omnichannel.order.client.dto.StockAvailabilityItemRequest;
import com.omnichannel.order.client.dto.StockAvailabilityItemResponse;
import com.omnichannel.order.client.dto.StockAvailabilityRequest;
import com.omnichannel.order.client.dto.StockAvailabilityResponse;
import com.omnichannel.order.dto.CreateOrderRequest;
import com.omnichannel.order.exception.StockAvailabilityRejectedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StockAvailabilityService {

    private final StockAvailabilityClientGateway stockAvailabilityClientGateway;

    public StockAvailabilityService(StockAvailabilityClientGateway stockAvailabilityClientGateway) {
        this.stockAvailabilityClientGateway = stockAvailabilityClientGateway;
    }

    public void assertAvailable(CreateOrderRequest request) {
        StockAvailabilityResponse response = stockAvailabilityClientGateway.checkAvailability(toStockRequest(request));
        if (!response.available()) {
            throw new StockAvailabilityRejectedException(toRejectedMessage(response.items()));
        }
    }

    private StockAvailabilityRequest toStockRequest(CreateOrderRequest request) {
        List<StockAvailabilityItemRequest> items = request.items().stream()
                .map(item -> new StockAvailabilityItemRequest(item.productCode(), item.quantity()))
                .toList();
        return new StockAvailabilityRequest(items);
    }

    private String toRejectedMessage(List<StockAvailabilityItemResponse> items) {
        String unavailableItems = items.stream()
                .filter(item -> !item.available())
                .map(item -> item.productCode() + " requested=" + item.requestedQuantity()
                        + " available=" + item.availableQuantity()
                        + " reason=" + item.reason())
                .collect(Collectors.joining("; "));
        return "Stock availability check failed: " + unavailableItems;
    }
}
