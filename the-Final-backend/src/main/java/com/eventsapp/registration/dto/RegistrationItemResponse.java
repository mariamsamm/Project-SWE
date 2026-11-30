package com.eventsapp.registration.dto;

import java.math.BigDecimal;

public record RegistrationItemResponse(Long ticketCategoryId, String ticketName, int quantity, BigDecimal unitPrice) {
}
