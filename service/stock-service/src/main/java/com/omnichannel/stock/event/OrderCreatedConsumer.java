package com.omnichannel.stock.event;

import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
import com.omnichannel.stock.service.StockService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class OrderCreatedConsumer {

    private static final String ITEMS_FIELD = "items";
    private static final String PRODUCT_CODE_FIELD = "productCode";
    private static final String QUANTITY_FIELD = "quantity";

    private final StockService stockService;
    private final StockEventPublisher stockEventPublisher;

    public OrderCreatedConsumer(StockService stockService, StockEventPublisher stockEventPublisher) {
        this.stockService = stockService;
        this.stockEventPublisher = stockEventPublisher;
    }

    @KafkaListener(topics = "${app.kafka.topics.order-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        if (!OrderEventType.ORDER_CREATED.equals(event.eventType())) {
            return;
        }

        try {
            boolean processed = stockService.reserveOrderFromEvent(event.eventId(), event.eventType(), extractItems(event));
            if (processed) {
                stockEventPublisher.publishStockReserved(event.orderNumber(), event.correlationId());
            }
        } catch (InsufficientStockException exception) {
            stockEventPublisher.publishStockReservationFailed(
                    event.orderNumber(),
                    event.correlationId(),
                    StockReservationFailureReason.INSUFFICIENT_STOCK
            );
        } catch (ProductStockNotFoundException exception) {
            stockEventPublisher.publishStockReservationFailed(
                    event.orderNumber(),
                    event.correlationId(),
                    StockReservationFailureReason.PRODUCT_STOCK_NOT_FOUND
            );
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
