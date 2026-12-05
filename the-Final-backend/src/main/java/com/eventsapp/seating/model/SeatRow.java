package com.eventsapp.seating.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Table "seat_rows": one row of a seat map, from the stage (rowIndex 0) to the back.
 * A walkway row has no seats and no label; the other rows are labelled A, B, C ... (skipping walkways).
 */
@Entity
@Table(name = "seat_rows")
public class SeatRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "seat_map_id", nullable = false)
    private Long seatMapId;

    @Column(name = "row_index", nullable = false)
    private int rowIndex;

    @Column(name = "label", length = 4)
    private String label;

    @Column(name = "is_walkway", nullable = false)
    private boolean walkway;

    public SeatRow() {
    }

    public SeatRow(Long seatMapId, int rowIndex, String label, boolean walkway) {
        this.seatMapId = seatMapId;
        this.rowIndex = rowIndex;
        this.label = label;
        this.walkway = walkway;
    }

    public Long getId() { return id; }
    public Long getSeatMapId() { return seatMapId; }
    public int getRowIndex() { return rowIndex; }
    public String getLabel() { return label; }
    public boolean isWalkway() { return walkway; }
}
