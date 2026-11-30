package com.eventsapp.registration.dto;

import com.eventsapp.registration.model.RegistrationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RegistrationResponse(
        Long id,
        Long eventId,
        String eventName,
        Long userId,
        String participantName,
        String participantEmail,
        RegistrationStatus status,
        String ticketCode,
        BigDecimal totalAmount,
        List<RegistrationItemResponse> items,
        LocalDateTime decidedAt,
        LocalDateTime checkedInAt,
        LocalDateTime createdAt) {
}
