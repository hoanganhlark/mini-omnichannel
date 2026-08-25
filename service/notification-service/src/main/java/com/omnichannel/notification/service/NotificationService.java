package com.omnichannel.notification.service;

import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.dto.NotificationResponse;
import com.omnichannel.notification.entity.Notification;
import com.omnichannel.notification.entity.ProcessedEvent;
import com.omnichannel.notification.repository.NotificationRepository;
import com.omnichannel.notification.repository.ProcessedEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            ProcessedEventRepository processedEventRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        Notification notification = new Notification(request.orderNumber(), request.type(), request.message());
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    @Transactional
    public boolean createFromEvent(UUID eventId, String eventType, CreateNotificationRequest request) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException exception) {
            return false;
        }

        Notification notification = new Notification(request.orderNumber(), request.type(), request.message());
        notificationRepository.save(notification);
        return true;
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
