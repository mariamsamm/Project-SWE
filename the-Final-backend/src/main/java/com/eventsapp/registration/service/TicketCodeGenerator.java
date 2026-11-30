package com.eventsapp.registration.service;

import com.eventsapp.registration.repository.RegistrationRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Makes the unique ticket code of a booking, like EH-3F2A-91C0 (12 characters, the column holds 20). */
@Component
public class TicketCodeGenerator {

    private final RegistrationRepository registrations;

    public TicketCodeGenerator(RegistrationRepository registrations) {
        this.registrations = registrations;
    }

    public String next() {
        for (int attempt = 0; attempt < 20; attempt++) {
            String hex = UUID.randomUUID().toString().replace("-", "").toUpperCase();
            String code = "EH-" + hex.substring(0, 4) + "-" + hex.substring(4, 8);
            if (!registrations.existsByTicketCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not create a unique ticket code");
    }
}
