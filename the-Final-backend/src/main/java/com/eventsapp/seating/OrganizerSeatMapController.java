package com.eventsapp.seating;

import com.eventsapp.seating.dto.SeatLayout;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The hall the organizer draws for one of their events (Create event page, Tickets step).
 *   GET /api/organizers/{organizerId}/events/{eventId}/seat-map
 *   PUT /api/organizers/{organizerId}/events/{eventId}/seat-map
 *       { enabled, rows, cols, aisleCols, aisleRows, sections, grid }   (see SeatLayout)
 */
@RestController
@RequestMapping("/api/organizers/{organizerId}/events/{eventId}/seat-map")
public class OrganizerSeatMapController {

    private final SeatingService seating;

    public OrganizerSeatMapController(SeatingService seating) {
        this.seating = seating;
    }

    @GetMapping
    public SeatLayout get(@PathVariable Long organizerId, @PathVariable Long eventId) {
        return seating.layout(organizerId, eventId);
    }

    @PutMapping
    public SeatLayout save(@PathVariable Long organizerId, @PathVariable Long eventId,
                           @RequestBody SeatLayout layout) {
        return seating.saveLayout(organizerId, eventId, layout);
    }
}
