package com.eventsapp.seating;

import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.seating.dto.SeatMapResponse;
import com.eventsapp.seating.dto.SeatSelectionRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seat map for the event page.
 *   GET  /api/events/{eventId}/seat-map?userId=3          everyone (userId optional)
 *   POST /api/participants/{participantId}/seats/hold      { eventId, seatIds }  10-minute hold
 *   POST /api/participants/{participantId}/seats/release   { eventId, seatIds }  (empty seatIds = all mine)
 *   POST /api/participants/{participantId}/seats/book      { eventId }           held seats -> booking
 */
@RestController
public class SeatMapController {

    private final SeatingService seating;

    public SeatMapController(SeatingService seating) {
        this.seating = seating;
    }

    @GetMapping("/api/events/{eventId}/seat-map")
    public SeatMapResponse seatMap(@PathVariable Long eventId,
                                   @RequestParam(required = false) Long userId) {
        return seating.seatMap(eventId, userId);
    }

    @PostMapping("/api/participants/{participantId}/seats/hold")
    public SeatMapResponse hold(@PathVariable Long participantId,
                                @Valid @RequestBody SeatSelectionRequest request) {
        return seating.hold(participantId, request.eventId(), request.seatIds());
    }

    @PostMapping("/api/participants/{participantId}/seats/release")
    public SeatMapResponse release(@PathVariable Long participantId,
                                   @Valid @RequestBody SeatSelectionRequest request) {
        return seating.release(participantId, request.eventId(), request.seatIds());
    }

    @PostMapping("/api/participants/{participantId}/seats/book")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse book(@PathVariable Long participantId,
                                     @Valid @RequestBody SeatSelectionRequest request) {
        return seating.book(participantId, request.eventId());
    }
}
