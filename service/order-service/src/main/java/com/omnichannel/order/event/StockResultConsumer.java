package com.omnichannel.order.event;

import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.common.web.CorrelationIdFilter;
import com.omnichannel.order.service.OrderService;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StockResultConsumer {

    private final OrderService orderService;

    public StockResultConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = "${app.kafka.topics.stock-events.name}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        CorrelationIdContext.set(event.correlationId());
        MDC.put(CorrelationIdFilter.MDC_KEY, event.correlationId().toString());
        try {
            if (StockEventType.STOCK_RESERVED.equals(event.eventType())) {
                orderService.confirmFromEvent(event.eventId(), event.eventType(), event.orderNumber());
            }

            if (StockEventType.STOCK_RESERVATION_FAILED.equals(event.eventType())) {
                orderService.rejectFromEvent(event.eventId(), event.eventType(), event.orderNumber());
            }

            if (StockEventType.STOCK_RELEASED.equals(event.eventType())) {
                orderService.completeCancellationFromEvent(event.eventId(), event.eventType(), event.orderNumber());
            }
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
            CorrelationIdContext.clear();
        }
    }
}
