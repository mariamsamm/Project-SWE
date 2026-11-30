package com.eventsapp.organizer.controller;

import com.eventsapp.organizer.dto.CategoryResponse;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.service.EventService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The homepage: no login needed. Only PUBLISHED events are shown. */
@RestController
@RequestMapping("/api")
public class PublicEventController {

    private final EventService service;

    public PublicEventController(EventService service) {
        this.service = service;
    }

    /** Published events that have not finished. Optional ?categoryId=3 filter. */
    @GetMapping("/events")
    public List<EventResponse> published(@RequestParam(required = false) Integer categoryId) {
        return service.listPublished(categoryId);
    }

    @GetMapping("/events/{eventId}")
    public EventResponse get(@PathVariable Long eventId) {
        return service.getPublished(eventId);
    }

    /** The choices of the Category dropdown. */
    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return service.listCategories();
    }
}
