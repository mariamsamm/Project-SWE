package com.eventsapp.registration.service;

import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
public class SeatService {

    private static final List<RegistrationStatus> RESERVING =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED);

    private final RegistrationRepository registrations;

    public SeatService(RegistrationRepository registrations) {
        this.registrations = registrations;
    }

 
    @Transactional(readOnly = true)
    public Map<Long, Integer> reservedByCategory(Long eventId) {
        Map<Long, Integer> reserved = new HashMap<>();
        for (Registration r : registrations.findByEventIdAndStatusIn(eventId, RESERVING)) {
            for (RegistrationItem item : r.getItems()) {
                reserved.merge(item.getTicketCategoryId(), item.getQuantity(), Integer::sum);
            }
        }
        return reserved;
    }


    @Transactional(readOnly = true)
    public boolean hasRegistrations(Long eventId) {
        return registrations.existsByEventId(eventId);
    }
}
