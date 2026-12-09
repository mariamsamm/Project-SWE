package com.eventsapp.user.model;

/** The role decides which page opens after login. */
public enum Role {
    PARTICIPANT,
    ORGANIZER,
    ADMIN,
    /** Scans ticket QR codes at the door of the events assigned to them (ushers dashboard). */
    USHER
}


