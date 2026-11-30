package com.eventsapp.organizer.repository;

import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByOrganizerIdOrderByStartDateTimeAsc(Long organizerId);

    Optional<Event> findByIdAndOrganizerId(Long id, Long organizerId);

    /** For the admin: every event. */
    List<Event> findAllByOrderByStartDateTimeAsc();

    /** For the admin: events with one status (PENDING_REVIEW = waiting for review). */
    List<Event> findByStatusOrderByStartDateTimeAsc(EventStatus status);

    /** For the homepage: published events that have not finished yet. */
    List<Event> findByStatusAndEndDateTimeAfterOrderByStartDateTimeAsc(EventStatus status, LocalDateTime now);

    long countByStatus(EventStatus status);
}
