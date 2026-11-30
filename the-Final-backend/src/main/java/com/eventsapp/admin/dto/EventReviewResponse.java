package com.eventsapp.admin.dto;

import com.eventsapp.admin.model.Decision;
import com.eventsapp.admin.model.EventReview;

import java.time.LocalDateTime;

public record EventReviewResponse(Long id, Long eventId, Long adminId, Decision decision,
                                  String feedback, LocalDateTime reviewedAt) {

    public static EventReviewResponse from(EventReview r) {
        return new EventReviewResponse(r.getId(), r.getEventId(), r.getAdminId(),
                r.getDecision(), r.getFeedback(), r.getReviewedAt());
    }
}
