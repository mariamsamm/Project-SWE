package com.eventsapp.history.dto;

import java.util.List;

/** One page of history, newest first. */
public record HistoryPageResponse(
        List<UserHistoryResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages) {
}
