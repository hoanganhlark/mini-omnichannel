package com.omnichannel.notification.controller;

import com.omnichannel.notification.dto.CreateNotificationRequest;
import com.omnichannel.notification.dto.NotificationResponse;
import com.omnichannel.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    ResponseEntity<NotificationResponse> create(@Valid @RequestBody CreateNotificationRequest request) {
        NotificationResponse response = notificationService.create(request);
        return ResponseEntity
                .created(URI.create("/api/notifications/" + response.id()))
                .body(response);
    }

    @GetMapping
    ResponseEntity<List<NotificationResponse>> getAll() {
        return ResponseEntity.ok(notificationService.getAll());
    }

    @GetMapping("/order/{orderNumber}")
    ResponseEntity<List<NotificationResponse>> getByOrderNumber(@PathVariable String orderNumber) {
        return ResponseEntity.ok(notificationService.getByOrderNumber(orderNumber));
    }
}
