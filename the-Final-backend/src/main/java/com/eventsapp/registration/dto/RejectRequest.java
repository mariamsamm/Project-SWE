package com.eventsapp.registration.dto;

import jakarta.validation.constraints.Size;

/** The reason is optional. It is sent to the participant in a notification (the database does not store it). */
public record RejectRequest(
        @Size(max = 300, message = "reason is too long (max 300 characters)") String reason) {
}
