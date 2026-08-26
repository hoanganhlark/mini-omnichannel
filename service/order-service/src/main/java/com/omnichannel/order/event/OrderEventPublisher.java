package com.omnichannel.order.event;

import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.order.dto.OrderItemResponse;
import com.omnichannel.order.dto.OrderResponse;
import com.omnichannel.order.service.OutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class OrderEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderEventPublisher.class);
    private static final String SERVICE_NAME = "order-service";

    private final OutboxService outboxService;
    private final String orderEventsTopic;

    public OrderEventPublisher(
            OutboxService outboxService,
            @Value("${app.kafka.topics.order-events.name}") String orderEventsTopic
    ) {
        this.outboxService = outboxService;
        this.orderEventsTopic = orderEventsTopic;
    }

    public void publishOrderCreated(OrderResponse order) {
        UUID correlationId = CorrelationIdContext.getOrCreate();
        List<Map<String, Object>> items = order.items().stream()
                .map(this::toItemPayload)
                .toList();

        Map<String, Object> payload = Map.of(
                "orderNumber", order.orderNumber(),
                "items", items
        );
        publish(OrderEventType.ORDER_CREATED, order.orderNumber(), correlationId, payload);
    }

    public void publishOrderConfirmed(String orderNumber, UUID correlationId) {
        publish(OrderEventType.ORDER_CONFIRMED, orderNumber, correlationId, Map.of("orderNumber", orderNumber));
    }

    public void publishOrderRejected(String orderNumber, UUID correlationId) {
        publish(OrderEventType.ORDER_REJECTED, orderNumber, correlationId, Map.of("orderNumber", orderNumber));
    }

    public void publishOrderCancellationRequested(OrderResponse order) {
        UUID correlationId = CorrelationIdContext.getOrCreate();
        List<Map<String, Object>> items = order.items().stream()
                .map(this::toItemPayload)
                .toList();

        Map<String, Object> payload = Map.of(
                "orderNumber", order.orderNumber(),
                "items", items
        );
        publish(OrderEventType.ORDER_CANCELLATION_REQUESTED, order.orderNumber(), correlationId, payload);
    }

    public void publishOrderCancelled(String orderNumber, UUID correlationId) {
        publish(OrderEventType.ORDER_CANCELLED, orderNumber, correlationId, Map.of("orderNumber", orderNumber));
    }

    private void publish(String eventType, String orderNumber, UUID correlationId, Map<String, Object> payload) {
        outboxService.saveOrderEvent(eventType, orderNumber, correlationId, payload, orderEventsTopic);
        LOGGER.info(
                "service={} operation=publish-event result=enqueued correlationId={} orderNumber={} eventType={}",
                SERVICE_NAME,
                correlationId,
                orderNumber,
                eventType
        );
    }

    private Map<String, Object> toItemPayload(OrderItemResponse item) {
        return Map.of(
                "productCode", item.productCode(),
                "quantity", item.quantity()
        );
    }
}
