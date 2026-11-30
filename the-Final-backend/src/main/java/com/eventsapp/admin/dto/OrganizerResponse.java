package com.eventsapp.admin.dto;

import java.time.LocalDateTime;

public record OrganizerResponse(Long userId, String fullName, String email, boolean active,
                                String organizationName, String department, String bio,
                                Long approvedBy, LocalDateTime approvedAt) {
}
