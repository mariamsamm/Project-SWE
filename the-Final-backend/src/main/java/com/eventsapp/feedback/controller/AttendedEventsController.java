package com.eventsapp.feedback.controller;

import com.eventsapp.feedback.dto.AttendedEventResponse;
import com.eventsapp.feedback.dto.QuickFeedbackRequest;
import com.eventsapp.feedback.service.AttendedEventsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Events the user attended (confirmed ticket, date has passed), shown on the My feedback page
 * with a star rating and a text box. userId is the logged-in user, like the other controllers.
 */
@RestController
@RequestMapping("/api/users/{userId}/feedback/attended")
public class AttendedEventsController {

    private final AttendedEventsService service;

    public AttendedEventsController(AttendedEventsService service) {
        this.service = service;
    }

    /** Past events with a confirmed ticket, newest first, with the rating if already given. */
    @GetMapping
    public List<AttendedEventResponse> attended(@PathVariable Long userId) {
        return service.attended(userId);
    }

    /** Rate an attended event (first time creates the feedback, later times update it). */
    @PutMapping("/{eventId}")
    public AttendedEventResponse rate(@PathVariable Long userId, @PathVariable Long eventId,
                                      @Valid @RequestBody QuickFeedbackRequest request) {
        return service.rate(userId, eventId, request);
    }
}
