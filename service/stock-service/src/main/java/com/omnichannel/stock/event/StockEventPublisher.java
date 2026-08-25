package com.omnichannel.stock.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class StockEventPublisher {

    private final KafkaTemplate<String, EventEnvelope> kafkaTemplate;
    private final String stockEventsTopic;

    public StockEventPublisher(
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            @Value("${app.kafka.topics.stock-events}") String stockEventsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.stockEventsTopic = stockEventsTopic;
    }

    public void publishStockReserved(String orderNumber, UUID correlationId) {
        Map<String, Object> payload = Map.of("orderNumber", orderNumber);
        publish(StockEventType.STOCK_RESERVED, orderNumber, correlationId, payload);
    }

    public void publishStockReservationFailed(String orderNumber, UUID correlationId, String reason) {
        Map<String, Object> payload = Map.of(
                "orderNumber", orderNumber,
                "reason", reason
        );
        publish(StockEventType.STOCK_RESERVATION_FAILED, orderNumber, correlationId, payload);
    }

    public void publishStockReleased(String orderNumber, UUID correlationId) {
        Map<String, Object> payload = Map.of("orderNumber", orderNumber);
        publish(StockEventType.STOCK_RELEASED, orderNumber, correlationId, payload);
    }

    private void publish(String eventType, String orderNumber, UUID correlationId, Map<String, Object> payload) {
        EventEnvelope event = EventEnvelope.create(eventType, orderNumber, correlationId, payload);
        kafkaTemplate.send(stockEventsTopic, orderNumber, event);
    }
}
