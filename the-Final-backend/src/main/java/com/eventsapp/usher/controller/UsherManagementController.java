package com.eventsapp.usher.controller;

import com.eventsapp.usher.dto.CreateUsherRequest;
import com.eventsapp.usher.dto.UsherResponse;
import com.eventsapp.usher.service.UsherManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The admin makes usher accounts; the organizer chooses which ushers work at each of his events. */
@RestController
@RequestMapping("/api")
public class UsherManagementController {

    private final UsherManagementService service;

    public UsherManagementController(UsherManagementService service) {
        this.service = service;
    }

    // ---------- admin ----------

    @PostMapping("/admin/{adminId}/ushers")
    @ResponseStatus(HttpStatus.CREATED)
    public UsherResponse create(@PathVariable Long adminId, @Valid @RequestBody CreateUsherRequest request) {
        return service.create(adminId, request);
    }

    @PostMapping("/admin/{adminId}/ushers/promote/{userId}")
    public UsherResponse promote(@PathVariable Long adminId, @PathVariable Long userId) {
        return service.promote(adminId, userId);
    }

    @GetMapping("/admin/{adminId}/ushers")
    public List<UsherResponse> ushersForAdmin(@PathVariable Long adminId) {
        return service.allUshers(adminId);
    }

    // ---------- organizer ----------

    /** All ushers, to choose from. */
    @GetMapping("/organizers/{organizerId}/ushers")
    public List<UsherResponse> ushersForOrganizer(@PathVariable Long organizerId) {
        return service.allUshers(organizerId);
    }

    @GetMapping("/organizers/{organizerId}/events/{eventId}/ushers")
    public List<UsherResponse> ushersOfEvent(@PathVariable Long organizerId, @PathVariable Long eventId) {
        return service.ushersOfEvent(organizerId, eventId);
    }

    @PostMapping("/organizers/{organizerId}/events/{eventId}/ushers/{usherId}")
    @ResponseStatus(HttpStatus.CREATED)
    public UsherResponse assign(@PathVariable Long organizerId, @PathVariable Long eventId,
                                @PathVariable Long usherId) {
        return service.assign(organizerId, eventId, usherId);
    }

    @DeleteMapping("/organizers/{organizerId}/events/{eventId}/ushers/{usherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassign(@PathVariable Long organizerId, @PathVariable Long eventId, @PathVariable Long usherId) {
        service.unassign(organizerId, eventId, usherId);
    }
}
