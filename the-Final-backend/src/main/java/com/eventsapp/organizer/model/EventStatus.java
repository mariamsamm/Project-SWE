package com.eventsapp.organizer.model;

/** Same values as the CHECK rule of the events table. */
public enum EventStatus {
    DRAFT,
    PENDING_REVIEW,
    REVISION_REQUIRED,
    PUBLISHED,
    REJECTED,
    CANCELLED
}
