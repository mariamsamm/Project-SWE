package com.eventsapp.admin.dto;

import jakarta.validation.constraints.NotNull;

public record SetActiveRequest(@NotNull(message = "active is required (true or false)") Boolean active) {
}
