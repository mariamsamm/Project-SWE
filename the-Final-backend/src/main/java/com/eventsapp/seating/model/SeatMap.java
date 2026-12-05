package com.eventsapp.seating.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table "seat_maps": the hall the organizer drew for one event (one seat map per event).
 * The drawing is a grid of rowCount x columnCount places. Walkway columns are kept in
 * "seat_walkway_columns"; walkway rows are rows marked as walkways in "seat_rows".
 */
@Entity
@Table(name = "seat_maps")
public class SeatMap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private Long eventId;

    /** Only THEATRE for now (arena, stadium and open-air come later). */
    @Column(name = "layout", nullable = false, length = 20)
    private String layout = "THEATRE";

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "column_count", nullable = false)
    private int columnCount;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "seat_walkway_columns", joinColumns = @JoinColumn(name = "seat_map_id"))
    @Column(name = "column_index", nullable = false)
    private List<Integer> walkwayColumns = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public SeatMap() {
    }

    public SeatMap(Long eventId, int rowCount, int columnCount, List<Integer> walkwayColumns) {
        this.eventId = eventId;
        this.rowCount = rowCount;
        this.columnCount = columnCount;
        this.walkwayColumns = new ArrayList<>(walkwayColumns);
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public String getLayout() { return layout; }
    public int getRowCount() { return rowCount; }
    public int getColumnCount() { return columnCount; }
    public List<Integer> getWalkwayColumns() { return walkwayColumns; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
