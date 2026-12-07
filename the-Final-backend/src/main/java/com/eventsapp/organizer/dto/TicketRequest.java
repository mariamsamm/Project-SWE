package com.eventsapp.organizer.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One ticket type of an event. name, price and capacity are required;
 * everything after them is optional (leave it out or null = not used).
 */
public record TicketRequest(
        @NotBlank(message = "ticket name is required")
        @Size(max = 100, message = "ticket name is too long (max 100 characters)") String name,
        @NotNull(message = "ticket price is required")
        @DecimalMin(value = "0.0", message = "ticket price cannot be negative")
        @DecimalMax(value = "99999999.99", message = "ticket price is too large") BigDecimal price,
        @NotNull(message = "ticket capacity is required")
        @Min(value = 1, message = "ticket capacity must be at least 1") Integer capacity,
        @Size(max = 200, message = "ticket description is too long (max 200 characters)") String description,
        LocalDateTime saleStart,
        LocalDateTime saleEnd,
        @Min(value = 1, message = "max per order must be at least 1")
        @Max(value = 10, message = "max per order cannot be more than 10") Integer maxPerOrder,
        Boolean paused) {
}
