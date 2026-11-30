package com.eventsapp.registration.model;

/** Same values as the CHECK rule of the registrations table. PENDING happens only on MANUAL events. */
public enum RegistrationStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED
}
