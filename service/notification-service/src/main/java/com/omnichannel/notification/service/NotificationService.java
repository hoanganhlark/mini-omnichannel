package com.omnichannel.notification.service;

import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.dto.NotificationResponse;
import com.omnichannel.notification.entity.Notification;
import com.omnichannel.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        Notification notification = new Notification(request.orderNumber(), request.type(), request.message());
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAll() {
        return notificationRepository.findAll().stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getByOrderNumber(String orderNumber) {
        return notificationRepository.findByOrderNumberOrderByCreatedAtDesc(orderNumber).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
