package com.omnichannel.order.service;

import com.omnichannel.order.client.StockClient;
import com.omnichannel.order.client.dto.StockAvailabilityRequest;
import com.omnichannel.order.client.dto.StockAvailabilityResponse;
import com.omnichannel.order.exception.StockAvailabilityUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

@Service
public class StockAvailabilityClientGateway {

    private static final String STOCK_SERVICE_RESILIENCE_NAME = "stockService";

    private final StockClient stockClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public StockAvailabilityClientGateway(
            StockClient stockClient,
            CircuitBreakerRegistry circuitBreakerRegistry,
            RetryRegistry retryRegistry
    ) {
        this.stockClient = stockClient;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker(STOCK_SERVICE_RESILIENCE_NAME);
        this.retry = retryRegistry.retry(STOCK_SERVICE_RESILIENCE_NAME);
    }

    public StockAvailabilityResponse checkAvailability(StockAvailabilityRequest request) {
        Supplier<StockAvailabilityResponse> stockCheck = () -> stockClient.checkAvailability(request);
        Supplier<StockAvailabilityResponse> protectedStockCheck = CircuitBreaker.decorateSupplier(circuitBreaker, stockCheck);
        Supplier<StockAvailabilityResponse> retryingStockCheck = Retry.decorateSupplier(retry, protectedStockCheck);
        try {
            return retryingStockCheck.get();
        } catch (RuntimeException exception) {
            throw new StockAvailabilityUnavailableException(exception);
        }
    }
}
