package com.eventsapp.usher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What the camera read from the QR code. The QR code only holds the random ticket code (e.g. EH-3F2A-91C0),
 * never the name, email or phone of the attendee.
 */
public record ScanRequest(
        @NotBlank(message = "qrData is required")
        @Size(max = 200, message = "qrData is too long")
        String qrData) {
}
