package com.eventsapp.arena;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

/** One saved arena of an organizer's event, offered as "Reuse an arena from another event". */
public record ArenaMapSummary(Long eventId, String eventName, LocalDateTime startDateTime, JsonNode layout) {
}
