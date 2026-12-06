package com.eventsapp.feedback.controller;

import com.eventsapp.feedback.dto.FeedbackFormResponse;
import com.eventsapp.feedback.dto.FeedbackRequest;
import com.eventsapp.feedback.dto.FeedbackResponse;
import com.eventsapp.feedback.dto.FeedbackStatsResponse;
import com.eventsapp.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * "Rate Your Experience!".
 * userId in the URL is the id of the logged-in user (same idea as the other controllers).
 */
@RestController
@RequestMapping("/api")
public class FeedbackController {

    private final FeedbackService service;

    public FeedbackController(FeedbackService service) {
        this.service = service;
    }

    // ---------- the form ----------

    /** The title, the two sections with their questions and the 1-5 star scale. */
    @GetMapping("/feedback/form")
    public FeedbackFormResponse form() {
        return service.form();
    }

    // ---------- the author ----------

    @PostMapping("/users/{userId}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse submit(@PathVariable Long userId, @Valid @RequestBody FeedbackRequest request) {
        return service.submit(userId, request);
    }

    /** Feedback sent by this user. */
    @GetMapping("/users/{userId}/feedback")
    public List<FeedbackResponse> mine(@PathVariable Long userId) {
        return service.mine(userId);
    }

    /** Replaces the answers (send the whole form again). Only the author may do it. */
    @PutMapping("/users/{userId}/feedback/{feedbackId}")
    public FeedbackResponse update(@PathVariable Long userId, @PathVariable Long feedbackId,
                                   @Valid @RequestBody FeedbackRequest request) {
        return service.update(userId, feedbackId, request);
    }

    /** Only the author may do it. */
    @DeleteMapping("/users/{userId}/feedback/{feedbackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long userId, @PathVariable Long feedbackId) {
        service.delete(userId, feedbackId);
    }

    // ---------- lists and numbers ----------

    @GetMapping("/feedback/events/{eventId}")
    public List<FeedbackResponse> forEvent(@PathVariable Long eventId) {
        return service.forEvent(eventId);
    }

    @GetMapping("/feedback/website")
    public List<FeedbackResponse> website() {
        return service.website();
    }

    /** Average event, organizer and website ratings and the number of feedbacks. Add ?eventId=2 for one event. */
    @GetMapping("/feedback/stats")
    public FeedbackStatsResponse stats(@RequestParam(required = false) Long eventId) {
        return service.stats(eventId);
    }
}
