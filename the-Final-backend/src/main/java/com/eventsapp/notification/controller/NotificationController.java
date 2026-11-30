package com.eventsapp.notification.controller;

import com.eventsapp.notification.dto.NotificationResponse;
import com.eventsapp.notification.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The notification bell: works for admins, organizers and participants. */
@RestController
@RequestMapping("/api/users/{userId}/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<NotificationResponse> list(@PathVariable Long userId) {
        return service.getFor(userId);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@PathVariable Long userId) {
        return Map.of("unread", service.unreadCount(userId));
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@PathVariable Long userId) {
        service.markAllRead(userId);
    }
}
