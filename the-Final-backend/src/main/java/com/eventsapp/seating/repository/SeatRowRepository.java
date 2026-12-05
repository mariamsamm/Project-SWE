package com.eventsapp.seating.repository;

import com.eventsapp.seating.model.SeatRow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeatRowRepository extends JpaRepository<SeatRow, Long> {

    List<SeatRow> findBySeatMapIdOrderByRowIndex(Long seatMapId);
}
