package com.eventsapp.registration.controller;

import com.eventsapp.registration.dto.CheckInRequest;
import com.eventsapp.registration.dto.EventStatsResponse;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.RejectRequest;
import com.eventsapp.registration.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The organizer manages the registrations of his events and scans tickets at the door. */
@RestController
@RequestMapping("/api/organizers/{organizerId}")
public class OrganizerRegistrationController {

    private final RegistrationService service;

    public OrganizerRegistrationController(RegistrationService service) {
        this.service = service;
    }

    /** Dashboard numbers for every event of the organizer. */
    @GetMapping("/stats")
    public List<EventStatsResponse> stats(@PathVariable Long organizerId) {
        return service.stats(organizerId);
    }

    @GetMapping("/events/{eventId}/registrations")
    public List<RegistrationResponse> registrations(@PathVariable Long organizerId, @PathVariable Long eventId) {
        return service.registrationsForEvent(organizerId, eventId);
    }

    @PostMapping("/registrations/{registrationId}/approve")
    public RegistrationResponse approve(@PathVariable Long organizerId, @PathVariable Long registrationId) {
        return service.approve(organizerId, registrationId);
    }

    /** The body is optional: { "reason": "..." }. */
    @PostMapping("/registrations/{registrationId}/reject")
    public RegistrationResponse reject(@PathVariable Long organizerId, @PathVariable Long registrationId,
                                       @Valid @RequestBody(required = false) RejectRequest request) {
        return service.reject(organizerId, registrationId, request == null ? null : request.reason());
    }

    /** Scan a ticket code at the door. */
    @PostMapping("/events/{eventId}/check-in")
    public RegistrationResponse checkIn(@PathVariable Long organizerId, @PathVariable Long eventId,
                                        @Valid @RequestBody CheckInRequest request) {
        return service.checkIn(organizerId, eventId, request.ticketCode());
    }
}
