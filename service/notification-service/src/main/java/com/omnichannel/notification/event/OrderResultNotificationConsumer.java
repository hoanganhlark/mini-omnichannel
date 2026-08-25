package com.omnichannel.notification.event;

import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.entity.NotificationType;
import com.omnichannel.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderResultNotificationConsumer {

    private static final String CONFIRMED_MESSAGE = "Order confirmed";
    private static final String REJECTED_MESSAGE = "Order rejected";
    private static final String CANCELLED_MESSAGE = "Order cancelled";

    private final NotificationService notificationService;

    public OrderResultNotificationConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.topics.order-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventEnvelope event) {
        if (OrderEventType.ORDER_CONFIRMED.equals(event.eventType())) {
            createNotification(event, NotificationType.ORDER_CONFIRMED, CONFIRMED_MESSAGE);
        }

        if (OrderEventType.ORDER_REJECTED.equals(event.eventType())) {
            createNotification(event, NotificationType.ORDER_REJECTED, REJECTED_MESSAGE);
        }

        if (OrderEventType.ORDER_CANCELLED.equals(event.eventType())) {
            createNotification(event, NotificationType.ORDER_CANCELLED, CANCELLED_MESSAGE);
        }
    }

    private void createNotification(EventEnvelope event, NotificationType type, String message) {
        notificationService.createFromEvent(
                event.eventId(),
                event.eventType(),
                new CreateNotificationRequest(event.orderNumber(), type, message)
        );
    }
}
