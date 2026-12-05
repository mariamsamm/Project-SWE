package com.eventsapp.seating.repository;

import com.eventsapp.seating.model.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findBySeatRowIdIn(Collection<Long> seatRowIds);
}
