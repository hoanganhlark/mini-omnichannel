package com.omnichannel.notification.dto;

import com.omnichannel.notification.entity.Notification;
import com.omnichannel.notification.entity.NotificationStatus;
import com.omnichannel.notification.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        String orderNumber,
        NotificationType type,
        NotificationStatus status,
        String message,
        Instant createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getOrderNumber(),
                notification.getType(),
                notification.getStatus(),
                notification.getMessage(),
                notification.getCreatedAt()
        );
    }
}
