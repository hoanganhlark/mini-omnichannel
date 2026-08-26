package com.omnichannel.notification.event;

import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.common.web.CorrelationIdFilter;
import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.entity.NotificationType;
import com.omnichannel.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderResultNotificationConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderResultNotificationConsumer.class);
    private static final String SERVICE_NAME = "notification-service";
    private static final String CONFIRMED_MESSAGE = "Order confirmed";
    private static final String REJECTED_MESSAGE = "Order rejected";
    private static final String CANCELLED_MESSAGE = "Order cancelled";

    private final NotificationService notificationService;

    public OrderResultNotificationConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.topics.order-events.name}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        CorrelationIdContext.set(event.correlationId());
        MDC.put(CorrelationIdFilter.MDC_KEY, event.correlationId().toString());
        try {
            if (OrderEventType.ORDER_CONFIRMED.equals(event.eventType())) {
                createNotification(event, NotificationType.ORDER_CONFIRMED, CONFIRMED_MESSAGE);
            }

            if (OrderEventType.ORDER_REJECTED.equals(event.eventType())) {
                createNotification(event, NotificationType.ORDER_REJECTED, REJECTED_MESSAGE);
            }

            if (OrderEventType.ORDER_CANCELLED.equals(event.eventType())) {
                createNotification(event, NotificationType.ORDER_CANCELLED, CANCELLED_MESSAGE);
            }
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
            CorrelationIdContext.clear();
        }
    }

    private void createNotification(EventEnvelope event, NotificationType type, String message) {
        boolean created = notificationService.createFromEvent(
                event.eventId(),
                event.eventType(),
                new CreateNotificationRequest(event.orderNumber(), type, message)
        );
        LOGGER.info(
                "service={} operation=consume-order-event result={} correlationId={} eventId={} orderNumber={} eventType={}",
                SERVICE_NAME,
                created ? "notification-created" : "duplicate-skipped",
                event.correlationId(),
                event.eventId(),
                event.orderNumber(),
                event.eventType()
        );
    }
}
