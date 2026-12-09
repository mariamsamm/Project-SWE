package com.eventsapp.usher.repository;

import com.eventsapp.usher.model.EventUsher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventUsherRepository extends JpaRepository<EventUsher, Long> {

    /** True if this usher may scan tickets of this event. */
    boolean existsByEventIdAndUsherId(Long eventId, Long usherId);

    Optional<EventUsher> findByEventIdAndUsherId(Long eventId, Long usherId);

    List<EventUsher> findByUsherIdOrderByEventIdAsc(Long usherId);

    List<EventUsher> findByEventIdOrderByAssignedAtAsc(Long eventId);
}
