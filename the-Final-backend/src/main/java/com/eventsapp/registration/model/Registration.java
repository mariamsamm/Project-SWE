package com.eventsapp.registration.model;

import com.eventsapp.common.exception.ConflictException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table "registrations": one row = one booking with one ticket code
 * (shown as a QR code by the frontend and scanned at check-in).
 */
@Entity
@Table(name = "registrations")
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    /** The id of the participant (users.id). */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RegistrationStatus status = RegistrationStatus.PENDING;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 20)
    private String ticketCode;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    /** Who confirmed or rejected it (the organizer). null when the event confirms automatically. */
    @Column(name = "decided_by")
    private Long decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    @Column(name = "checked_in_by")
    private Long checkedInBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ElementCollection
    @CollectionTable(name = "registration_items", joinColumns = @JoinColumn(name = "registration_id"))
    private List<RegistrationItem> items = new ArrayList<>();

    public Registration() {
    }

    public Registration(Long eventId, Long userId) {
        this.eventId = eventId;
        this.userId = userId;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void addItem(RegistrationItem item) {
        items.add(item);
    }

    /** PENDING -> CONFIRMED. decidedBy is the organizer, or null for automatic confirmation. */
    public void confirm(Long decidedBy) {
        if (status != RegistrationStatus.PENDING) {
            throw new ConflictException("Only pending registrations can be confirmed, this one is " + status + ".");
        }
        status = RegistrationStatus.CONFIRMED;
        this.decidedBy = decidedBy;
        decidedAt = LocalDateTime.now();
    }

    /** PENDING -> REJECTED. */
    public void reject(Long decidedBy) {
        if (status != RegistrationStatus.PENDING) {
            throw new ConflictException("Only pending registrations can be rejected, this one is " + status + ".");
        }
        status = RegistrationStatus.REJECTED;
        this.decidedBy = decidedBy;
        decidedAt = LocalDateTime.now();
    }

    /** A participant can cancel while pending or after confirmation (the tickets become free again). */
    public void cancel() {
        if (status != RegistrationStatus.PENDING && status != RegistrationStatus.CONFIRMED) {
            throw new ConflictException("Cannot cancel a registration that is " + status + ".");
        }
        if (checkedInAt != null) {
            throw new ConflictException("This ticket was already used at the event.");
        }
        status = RegistrationStatus.CANCELLED;
    }

    /** The organizer scans the ticket at the door. */
    public void checkIn(Long organizerId) {
        if (status != RegistrationStatus.CONFIRMED) {
            throw new ConflictException("This ticket is not confirmed (status: " + status + ").");
        }
        if (checkedInAt != null) {
            throw new ConflictException("This ticket was already used at " + checkedInAt + ".");
        }
        checkedInAt = LocalDateTime.now();
        checkedInBy = organizerId;
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getUserId() { return userId; }
    public RegistrationStatus getStatus() { return status; }
    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public Long getDecidedBy() { return decidedBy; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public LocalDateTime getCheckedInAt() { return checkedInAt; }
    public Long getCheckedInBy() { return checkedInBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<RegistrationItem> getItems() { return items; }
}
