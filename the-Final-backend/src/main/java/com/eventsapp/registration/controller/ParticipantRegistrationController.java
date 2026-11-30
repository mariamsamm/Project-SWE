package com.eventsapp.registration.controller;

import com.eventsapp.registration.dto.RegisterForEventRequest;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** participantId is the id of the logged-in PARTICIPANT. */
@RestController
@RequestMapping("/api/participants/{participantId}/registrations")
public class ParticipantRegistrationController {

    private final RegistrationService service;

    public ParticipantRegistrationController(RegistrationService service) {
        this.service = service;
    }

    /** "My tickets". */
    @GetMapping
    public List<RegistrationResponse> mine(@PathVariable Long participantId) {
        return service.myRegistrations(participantId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@PathVariable Long participantId,
                                         @Valid @RequestBody RegisterForEventRequest request) {
        return service.register(participantId, request.eventId(), request.items());
    }

    @PostMapping("/{registrationId}/cancel")
    public RegistrationResponse cancel(@PathVariable Long participantId, @PathVariable Long registrationId) {
        return service.cancel(participantId, registrationId);
    }
}
