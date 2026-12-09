package com.eventsapp.registration.repository;

import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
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

    /** Tickets already scanned at the door of one event, the latest first. */
    List<Registration> findByEventIdAndCheckedInAtIsNotNullOrderByCheckedInAtDesc(Long eventId);

    /**
     * Check-in in ONE database statement: it only changes the row if the ticket is still CONFIRMED and was
     * not scanned before. MySQL locks the row while it updates it, so when two ushers scan the same ticket at
     * the same moment only one of them gets 1 back; the other gets 0 (already used).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Registration r set r.checkedInAt = :now, r.checkedInBy = :scannedBy "
            + "where r.id = :id and r.checkedInAt is null and r.status = :confirmed")
    int markCheckedIn(@Param("id") Long id, @Param("scannedBy") Long scannedBy, @Param("now") LocalDateTime now,
                      @Param("confirmed") RegistrationStatus confirmed);

    /**
     * SELECT ... FOR UPDATE: reads the latest saved version of the row (not the old snapshot of the transaction)
     * and waits if another usher is checking the same ticket in right now.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Registration r where r.id = :id")
    Optional<Registration> lockById(@Param("id") Long id);
}
