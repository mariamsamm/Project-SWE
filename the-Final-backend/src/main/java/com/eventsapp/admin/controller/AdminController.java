package com.eventsapp.admin.controller;

import com.eventsapp.admin.dto.EventReviewResponse;
import com.eventsapp.admin.dto.OrganizerResponse;
import com.eventsapp.admin.dto.PromoteOrganizerRequest;
import com.eventsapp.admin.dto.ReportResponse;
import com.eventsapp.admin.dto.ReviewRequest;
import com.eventsapp.admin.dto.SetActiveRequest;
import com.eventsapp.admin.service.AdminService;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

/** The admin dashboard. adminId is the id of the logged-in ADMIN. */
@RestController
@RequestMapping("/api/admin/{adminId}")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    // ---------- events ----------

    /** All events, or ?status=PENDING_REVIEW to see only the requests waiting for review. */
    @GetMapping("/events")
    public List<EventResponse> events(@PathVariable Long adminId,
                                      @RequestParam(required = false) EventStatus status) {
        return service.listEvents(adminId, status);
    }

    @GetMapping("/events/{eventId}")
    public EventResponse event(@PathVariable Long adminId, @PathVariable Long eventId) {
        return service.getEvent(adminId, eventId);
    }

    @GetMapping("/events/{eventId}/reviews")
    public List<EventReviewResponse> reviews(@PathVariable Long adminId, @PathVariable Long eventId) {
        return service.getReviews(adminId, eventId);
    }

    /** Approve + publish on the homepage. The body is optional. */
    @PostMapping("/events/{eventId}/approve")
    public EventResponse approve(@PathVariable Long adminId, @PathVariable Long eventId,
                                 @Valid @RequestBody(required = false) ReviewRequest request) {
        return service.approveEvent(adminId, eventId, request == null ? null : request.feedback());
    }

    /** feedback = the reason (required). */
    @PostMapping("/events/{eventId}/reject")
    public EventResponse reject(@PathVariable Long adminId, @PathVariable Long eventId,
                                @Valid @RequestBody(required = false) ReviewRequest request) {
        return service.rejectEvent(adminId, eventId, request == null ? null : request.feedback());
    }

    /** feedback = what the organizer must change (required). */
    @PostMapping("/events/{eventId}/request-revision")
    public EventResponse requestRevision(@PathVariable Long adminId, @PathVariable Long eventId,
                                         @Valid @RequestBody(required = false) ReviewRequest request) {
        return service.requestRevision(adminId, eventId, request == null ? null : request.feedback());
    }

    /** Takes a published event off the homepage (it goes back to DRAFT). The body is optional. */
    @PostMapping("/events/{eventId}/unpublish")
    public EventResponse unpublish(@PathVariable Long adminId, @PathVariable Long eventId,
                                   @Valid @RequestBody(required = false) ReviewRequest request) {
        return service.unpublishEvent(adminId, eventId, request == null ? null : request.feedback());
    }

    // ---------- users and organizers ----------

    @GetMapping("/users")
    public List<UserResponse> users(@PathVariable Long adminId) {
        return service.listUsers(adminId);
    }

    @PutMapping("/users/{userId}/active")
    public UserResponse setActive(@PathVariable Long adminId, @PathVariable Long userId,
                                  @Valid @RequestBody SetActiveRequest request) {
        return service.setUserActive(adminId, userId, request.active());
    }

    @GetMapping("/organizers")
    public List<OrganizerResponse> organizers(@PathVariable Long adminId) {
        return service.listOrganizers(adminId);
    }

    /** Approve an existing user (by email) as an organizer. */
    @PostMapping("/organizers")
    @ResponseStatus(HttpStatus.CREATED)
    public OrganizerResponse addOrganizer(@PathVariable Long adminId,
                                          @Valid @RequestBody PromoteOrganizerRequest request) {
        return service.promoteToOrganizer(adminId, request);
    }

    // ---------- reports ----------

    @GetMapping("/reports")
    public ReportResponse reports(@PathVariable Long adminId) {
        return service.viewReports(adminId);
    }
}
