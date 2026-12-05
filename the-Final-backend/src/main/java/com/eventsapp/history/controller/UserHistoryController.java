package com.eventsapp.history.controller;

import com.eventsapp.history.dto.HistoryPageResponse;
import com.eventsapp.history.service.UserHistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * User history. Optional query parameters everywhere: action (for example LOGIN), page (starts at 0), size (max 100).
 * The newest action comes first.
 */
@RestController
@RequestMapping("/api")
public class UserHistoryController {

    private final UserHistoryService service;

    public UserHistoryController(UserHistoryService service) {
        this.service = service;
    }

    /** "My activity": the history of one user. */
    @GetMapping("/users/{userId}/history")
    public HistoryPageResponse myHistory(@PathVariable Long userId,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return service.getOwnHistory(userId, action, page, size);
    }

    /** Admin: everybody's history, or only one user's when userId is given. */
    @GetMapping("/admin/{adminId}/history")
    public HistoryPageResponse allHistory(@PathVariable Long adminId,
                                          @RequestParam(required = false) Long userId,
                                          @RequestParam(required = false) String action,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return service.getForAdmin(adminId, userId, action, page, size);
    }

    /** Admin: the history of one user. */
    @GetMapping("/admin/{adminId}/users/{userId}/history")
    public HistoryPageResponse userHistory(@PathVariable Long adminId,
                                           @PathVariable Long userId,
                                           @RequestParam(required = false) String action,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.getForAdmin(adminId, userId, action, page, size);
    }
}
