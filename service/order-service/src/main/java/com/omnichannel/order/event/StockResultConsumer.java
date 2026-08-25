package com.omnichannel.order.event;

import com.omnichannel.order.config.CorrelationIdContext;
import com.omnichannel.order.service.OrderService;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StockResultConsumer {

    private final OrderService orderService;
    private final OrderEventPublisher orderEventPublisher;

    public StockResultConsumer(OrderService orderService, OrderEventPublisher orderEventPublisher) {
        this.orderService = orderService;
        this.orderEventPublisher = orderEventPublisher;
    }

    @KafkaListener(topics = "${app.kafka.topics.stock-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        CorrelationIdContext.set(event.correlationId());
        MDC.put("correlationId", event.correlationId().toString());
        try {
            if (StockEventType.STOCK_RESERVED.equals(event.eventType())) {
                orderService.confirm(event.orderNumber());
                orderEventPublisher.publishOrderConfirmed(event.orderNumber(), event.correlationId());
            }

            if (StockEventType.STOCK_RESERVATION_FAILED.equals(event.eventType())) {
                orderService.reject(event.orderNumber());
                orderEventPublisher.publishOrderRejected(event.orderNumber(), event.correlationId());
            }

            if (StockEventType.STOCK_RELEASED.equals(event.eventType())) {
                boolean cancelled = orderService.completeCancellation(event.orderNumber());
                if (cancelled) {
                    orderEventPublisher.publishOrderCancelled(event.orderNumber(), event.correlationId());
                }
            }
        } finally {
            MDC.remove("correlationId");
            CorrelationIdContext.clear();
        }
    }
}
