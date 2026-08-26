package com.omnichannel.order.client;

import com.omnichannel.order.client.dto.StockAvailabilityRequest;
import com.omnichannel.order.client.dto.StockAvailabilityResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "stock-service", url = "${app.clients.stock-service.url}")
public interface StockClient {

    @PostMapping("/api/stocks/availability")
    StockAvailabilityResponse checkAvailability(@Valid @RequestBody StockAvailabilityRequest request);
}
