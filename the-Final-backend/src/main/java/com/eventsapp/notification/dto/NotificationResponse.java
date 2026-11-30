package com.eventsapp.notification.dto;

import com.eventsapp.notification.model.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String message, LocalDateTime createdAt, boolean read) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getMessage(), n.getCreatedAt(), n.isRead());
    }
}
