package com.omnichannel.stock.event;

import com.omnichannel.stock.config.CorrelationIdContext;
import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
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
    private final StockEventPublisher stockEventPublisher;
    private final boolean simulateStockFailure;
    private final Counter stockReservationFailedCounter;

    public OrderCreatedConsumer(
            StockService stockService,
            StockEventPublisher stockEventPublisher,
            MeterRegistry meterRegistry,
            @Value("${app.simulate-stock-failure:false}") boolean simulateStockFailure
    ) {
        this.stockService = stockService;
        this.stockEventPublisher = stockEventPublisher;
        this.simulateStockFailure = simulateStockFailure;
        this.stockReservationFailedCounter = meterRegistry.counter("stock.reservation.failed");
    }

    @KafkaListener(topics = "${app.kafka.topics.order-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        if (!OrderEventType.ORDER_CREATED.equals(event.eventType())
                && !OrderEventType.ORDER_CANCELLATION_REQUESTED.equals(event.eventType())) {
            return;
        }

        CorrelationIdContext.set(event.correlationId());
        MDC.put("correlationId", event.correlationId().toString());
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
                boolean processed = stockService.releaseOrderFromEvent(event.eventId(), event.eventType(), extractItems(event));
                if (processed) {
                    stockEventPublisher.publishStockReleased(event.orderNumber(), event.correlationId());
                }
                return;
            }

            try {
                boolean processed = stockService.reserveOrderFromEvent(event.eventId(), event.eventType(), extractItems(event));
                if (processed) {
                    stockEventPublisher.publishStockReserved(event.orderNumber(), event.correlationId());
                }
            } catch (InsufficientStockException exception) {
                publishReservationFailed(event, StockReservationFailureReason.INSUFFICIENT_STOCK);
            } catch (ProductStockNotFoundException exception) {
                publishReservationFailed(event, StockReservationFailureReason.PRODUCT_STOCK_NOT_FOUND);
            }
        } finally {
            MDC.remove("correlationId");
            CorrelationIdContext.clear();
        }
    }

    private void publishReservationFailed(EventEnvelope event, String reason) {
        stockReservationFailedCounter.increment();
        LOGGER.info(
                "service={} operation=reserve-stock result=failed correlationId={} eventId={} orderNumber={} reason={}",
                SERVICE_NAME,
                event.correlationId(),
                event.eventId(),
                event.orderNumber(),
                reason
        );
        stockEventPublisher.publishStockReservationFailed(event.orderNumber(), event.correlationId(), reason);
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
