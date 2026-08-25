package com.omnichannel.notification.service;

import com.omnichannel.notification.config.CorrelationIdContext;
import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.dto.NotificationResponse;
import com.omnichannel.notification.entity.Notification;
import com.omnichannel.notification.entity.ProcessedEvent;
import com.omnichannel.notification.repository.NotificationRepository;
import com.omnichannel.notification.repository.ProcessedEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);
    private static final String SERVICE_NAME = "notification-service";

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final Counter notificationsCreatedCounter;

    public NotificationService(
            NotificationRepository notificationRepository,
            ProcessedEventRepository processedEventRepository,
            MeterRegistry meterRegistry
    ) {
        this.notificationRepository = notificationRepository;
        this.processedEventRepository = processedEventRepository;
        this.notificationsCreatedCounter = meterRegistry.counter("notifications.created");
    }

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        Notification notification = new Notification(request.orderNumber(), request.type(), request.message());
        NotificationResponse response = NotificationResponse.from(notificationRepository.save(notification));
        notificationsCreatedCounter.increment();
        LOGGER.info(
                "service={} operation=create-notification result=created correlationId={} orderNumber={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                response.orderNumber()
        );
        return response;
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
        notificationsCreatedCounter.increment();
        LOGGER.info(
                "service={} operation=create-notification result=created correlationId={} eventId={} orderNumber={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                eventId,
                request.orderNumber()
        );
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
