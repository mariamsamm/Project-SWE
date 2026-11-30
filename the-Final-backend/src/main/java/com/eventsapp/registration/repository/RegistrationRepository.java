package com.eventsapp.registration.repository;

import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    List<Registration> findByEventIdOrderByIdAsc(Long eventId);

    List<Registration> findByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    List<Registration> findByUserIdOrderByIdDesc(Long userId);

    /** The pending or confirmed registration of this participant for this event, if any. */
    Optional<Registration> findFirstByUserIdAndEventIdAndStatusIn(
            Long userId, Long eventId, Collection<RegistrationStatus> statuses);

    Optional<Registration> findByTicketCode(String ticketCode);

    boolean existsByTicketCode(String ticketCode);

    boolean existsByEventId(Long eventId);
}
