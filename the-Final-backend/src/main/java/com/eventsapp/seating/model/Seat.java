package com.eventsapp.seating.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Table "seats": one chair in a row.
 *   ticketCategoryId = the section it belongs to (its ticket type sets the price)
 *   columnIndex      = where it is in the drawn grid (walkways included), for the 2D map and 3D view
 *   seatNumber       = the number printed on the ticket (1, 2, 3 ... inside its row)
 *   heldBy / heldUntil while someone has it in their 10-minute hold, registrationId once booked.
 */
@Entity
@Table(name = "seats")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "seat_row_id", nullable = false)
    private Long seatRowId;

    @Column(name = "ticket_category_id", nullable = false)
    private Long ticketCategoryId;

    @Column(name = "column_index", nullable = false)
    private int columnIndex;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(name = "held_by")
    private Long heldBy;

    @Column(name = "held_until")
    private LocalDateTime heldUntil;

    @Column(name = "registration_id")
    private Long registrationId;

    public Seat() {
    }

    public Seat(Long seatRowId, Long ticketCategoryId, int columnIndex, int seatNumber) {
        this.seatRowId = seatRowId;
        this.ticketCategoryId = ticketCategoryId;
        this.columnIndex = columnIndex;
        this.seatNumber = seatNumber;
    }

    public Long getId() { return id; }
    public Long getSeatRowId() { return seatRowId; }
    public Long getTicketCategoryId() { return ticketCategoryId; }
    public int getColumnIndex() { return columnIndex; }
    public int getSeatNumber() { return seatNumber; }
    public SeatStatus getStatus() { return status; }
    public Long getHeldBy() { return heldBy; }
    public LocalDateTime getHeldUntil() { return heldUntil; }
    public Long getRegistrationId() { return registrationId; }
}
