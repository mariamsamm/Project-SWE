package com.eventsapp.usher.controller;

import com.eventsapp.usher.dto.AssignedEventResponse;
import com.eventsapp.usher.dto.CheckInRecord;
import com.eventsapp.usher.dto.CheckInStatsResponse;
import com.eventsapp.usher.dto.ScanRequest;
import com.eventsapp.usher.dto.ScanResponse;
import com.eventsapp.usher.service.CheckInDashboardService;
import com.eventsapp.usher.service.TicketScanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The ushers dashboard. usherId is the id of the logged-in USHER (login with /api/auth/login, role "USHER").
 * Every call checks that the user is an active usher, so participants and organizers get 403 here.
 */
@RestController
@RequestMapping("/api/ushers/{usherId}")
public class UsherDashboardController {

    private final TicketScanService scanner;
    private final CheckInDashboardService dashboard;

    public UsherDashboardController(TicketScanService scanner, CheckInDashboardService dashboard) {
        this.scanner = scanner;
        this.dashboard = dashboard;
    }

    /** The events this usher works at. */
    @GetMapping("/events")
    public List<AssignedEventResponse> myEvents(@PathVariable Long usherId) {
        return dashboard.myEvents(usherId);
    }

    /** Check-in numbers of every event of this usher. */
    @GetMapping("/stats")
    public List<CheckInStatsResponse> allStats(@PathVariable Long usherId) {
        return dashboard.allStats(usherId);
    }

    /** Valid tickets, checked in, remaining (as tickets and as people) for one event. */
    @GetMapping("/events/{eventId}/stats")
    public CheckInStatsResponse stats(@PathVariable Long usherId, @PathVariable Long eventId) {
        return dashboard.stats(usherId, eventId);
    }

    /** Tickets already checked in at this event, the latest first. */
    @GetMapping("/events/{eventId}/check-ins")
    public List<CheckInRecord> checkIns(@PathVariable Long usherId, @PathVariable Long eventId) {
        return dashboard.checkIns(usherId, eventId);
    }

    /**
     * Scan a QR code at the door of an event. Body: { "qrData": "EH-3F2A-91C0" }.
     * 200 VALID, 409 ALREADY_USED / WRONG_EVENT / NOT_CONFIRMED, 404 INVALID, 410 CANCELLED.
     * The body is always a ScanResponse, so the dashboard can show the result.
     */
    @PostMapping("/events/{eventId}/scan")
    public ResponseEntity<ScanResponse> scan(@PathVariable Long usherId, @PathVariable Long eventId,
                                             @Valid @RequestBody ScanRequest request) {
        ScanResponse result = scanner.scan(usherId, eventId, request.qrData());
        return ResponseEntity.status(result.outcome().getHttpStatus()).body(result);
    }
}
