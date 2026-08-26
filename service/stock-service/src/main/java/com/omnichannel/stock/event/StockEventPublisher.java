package com.omnichannel.stock.event;

import com.omnichannel.stock.service.OutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class StockEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockEventPublisher.class);
    private static final String SERVICE_NAME = "stock-service";

    private final OutboxService outboxService;
    private final String stockEventsTopic;

    public StockEventPublisher(
            OutboxService outboxService,
            @Value("${app.kafka.topics.stock-events.name}") String stockEventsTopic
    ) {
        this.outboxService = outboxService;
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
        outboxService.saveStockEvent(eventType, orderNumber, correlationId, payload, stockEventsTopic);
        LOGGER.info(
                "service={} operation=publish-event result=enqueued correlationId={} orderNumber={} eventType={}",
                SERVICE_NAME,
                correlationId,
                orderNumber,
                eventType
        );
    }
}
