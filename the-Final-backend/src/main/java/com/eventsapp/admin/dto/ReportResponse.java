package com.eventsapp.admin.dto;

/** The admin's numbers (replaces the text report of the console version). */
public record ReportResponse(
        long eventsTotal,
        long draft,
        long pendingReview,
        long revisionRequired,
        long rejected,
        long published,
        long cancelled,
        long usersTotal,
        long admins,
        long organizers,
        long participants,
        long reviewsMade,
        long registrationsTotal) {
}
