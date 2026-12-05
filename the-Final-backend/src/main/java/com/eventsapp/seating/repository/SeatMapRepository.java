package com.eventsapp.seating.repository;

import com.eventsapp.seating.model.SeatMap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SeatMapRepository extends JpaRepository<SeatMap, Long> {

    Optional<SeatMap> findByEventId(Long eventId);

    boolean existsByEventId(Long eventId);
}
