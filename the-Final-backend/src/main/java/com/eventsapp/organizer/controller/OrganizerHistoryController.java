package com.eventsapp.organizer.controller;

import com.eventsapp.organizer.dto.FinishedEventResponse;
import com.eventsapp.organizer.dto.OrganizerProfileResponse;
import com.eventsapp.organizer.service.OrganizerHistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/organizers")
public class OrganizerHistoryController {

    private final OrganizerHistoryService service;

    public OrganizerHistoryController(OrganizerHistoryService service) {
        this.service = service;
    }

    /** The page opened when a user taps the organizer's name on a concert. */
    @GetMapping("/{organizerId}")
    public OrganizerProfileResponse profile(@PathVariable Long organizerId) {
        return service.profile(organizerId);
    }

    /** Finished concerts of that organizer only. */
    @GetMapping("/{organizerId}/history")
    public List<FinishedEventResponse> history(@PathVariable Long organizerId) {
        return service.publicHistory(organizerId);
    }
}