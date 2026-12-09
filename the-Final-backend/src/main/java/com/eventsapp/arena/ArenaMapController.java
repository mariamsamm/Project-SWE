package com.eventsapp.arena;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Standing arena maps.
 *   GET /api/events/{eventId}/arena-map                               everyone (event page 3D view)
 *   GET /api/organizers/{organizerId}/events/{eventId}/arena-map      the organizer's drawing
 *   PUT /api/organizers/{organizerId}/events/{eventId}/arena-map      { enabled, layout }   (see ArenaMap)
 *   GET /api/organizers/{organizerId}/arena-maps                      the organizer's saved arenas, to reuse one
 */
@RestController
public class ArenaMapController {

    private final ArenaMapService arenas;

    public ArenaMapController(ArenaMapService arenas) {
        this.arenas = arenas;
    }

    @GetMapping("/api/events/{eventId}/arena-map")
    public ArenaMap forEvent(@PathVariable Long eventId) {
        return arenas.forEvent(eventId);
    }

    @GetMapping("/api/organizers/{organizerId}/events/{eventId}/arena-map")
    public ArenaMap forOrganizer(@PathVariable Long organizerId, @PathVariable Long eventId) {
        return arenas.forOrganizer(organizerId, eventId);
    }

    @GetMapping("/api/organizers/{organizerId}/arena-maps")
    public List<ArenaMapSummary> list(@PathVariable Long organizerId) {
        return arenas.listForOrganizer(organizerId);
    }

    @PutMapping("/api/organizers/{organizerId}/events/{eventId}/arena-map")
    public ArenaMap save(@PathVariable Long organizerId, @PathVariable Long eventId,
                         @RequestBody ArenaMap request) {
        return arenas.save(organizerId, eventId, request);
    }
}
