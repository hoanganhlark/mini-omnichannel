package com.omnichannel.notification.dto;

import com.omnichannel.notification.entity.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateNotificationRequest(
        @NotBlank String orderNumber,
        @NotNull NotificationType type,
        @NotBlank String message
) {
}
