package com.omnichannel.stock.event;

import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.common.web.CorrelationIdFilter;
import com.omnichannel.stock.service.ReserveOrderResult;
import com.omnichannel.stock.service.StockService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.common.errors.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class OrderCreatedConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderCreatedConsumer.class);
    private static final String SERVICE_NAME = "stock-service";
    private static final String ITEMS_FIELD = "items";
    private static final String PRODUCT_CODE_FIELD = "productCode";
    private static final String QUANTITY_FIELD = "quantity";

    private final StockService stockService;
    private final boolean simulateStockFailure;
    private final Counter stockReservationFailedCounter;

    public OrderCreatedConsumer(
            StockService stockService,
            MeterRegistry meterRegistry,
            @Value("${app.simulate-stock-failure:false}") boolean simulateStockFailure
    ) {
        this.stockService = stockService;
        this.simulateStockFailure = simulateStockFailure;
        this.stockReservationFailedCounter = meterRegistry.counter("stock.reservation.failed");
    }

    @KafkaListener(topics = "${app.kafka.topics.order-events.name}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        if (!OrderEventType.ORDER_CREATED.equals(event.eventType())
                && !OrderEventType.ORDER_CANCELLATION_REQUESTED.equals(event.eventType())) {
            return;
        }

        CorrelationIdContext.set(event.correlationId());
        MDC.put(CorrelationIdFilter.MDC_KEY, event.correlationId().toString());
        try {
            LOGGER.info(
                    "service={} operation=consume-order-event result=started correlationId={} eventId={} orderNumber={} eventType={}",
                    SERVICE_NAME,
                    event.correlationId(),
                    event.eventId(),
                    event.orderNumber(),
                    event.eventType()
            );

            if (simulateStockFailure) {
                throw new TimeoutException("Simulated stock failure for DLT verification");
            }

            if (OrderEventType.ORDER_CANCELLATION_REQUESTED.equals(event.eventType())) {
                stockService.releaseOrderFromEvent(
                        event.eventId(),
                        event.eventType(),
                        event.orderNumber(),
                        event.correlationId(),
                        extractItems(event)
                );
                return;
            }

            ReserveOrderResult result = stockService.reserveOrderFromEvent(
                    event.eventId(),
                    event.eventType(),
                    event.orderNumber(),
                    event.correlationId(),
                    extractItems(event)
            );
            if (result == ReserveOrderResult.FAILED) {
                stockReservationFailedCounter.increment();
            }
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
            CorrelationIdContext.clear();
        }
    }

    private List<OrderCreatedItem> extractItems(EventEnvelope event) {
        Object items = event.payload().get(ITEMS_FIELD);
        if (!(items instanceof List<?> rawItems)) {
            throw new IllegalArgumentException("ORDER_CREATED payload must contain items");
        }

        return rawItems.stream()
                .map(this::toOrderCreatedItem)
                .toList();
    }

    private OrderCreatedItem toOrderCreatedItem(Object rawItem) {
        if (!(rawItem instanceof Map<?, ?> item)) {
            throw new IllegalArgumentException("ORDER_CREATED item payload is invalid");
        }

        Object productCode = item.get(PRODUCT_CODE_FIELD);
        Object quantity = item.get(QUANTITY_FIELD);
        if (!(productCode instanceof String productCodeValue) || !(quantity instanceof Number quantityValue)) {
            throw new IllegalArgumentException("ORDER_CREATED item payload is missing productCode or quantity");
        }

        return new OrderCreatedItem(productCodeValue, quantityValue.intValue());
    }
}
