package com.eventsapp.admin.dto;

import jakarta.validation.constraints.Size;

/**
 * The note of an admin decision.
 * Approve: optional. Reject: required (the reason). Request revision: required (what must change). Unpublish: optional.
 */
public record ReviewRequest(
        @Size(max = 1000, message = "feedback is too long (max 1000 characters)") String feedback) {
}
