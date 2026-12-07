package com.eventsapp.organizer.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Table "ticket_categories": one ticket type of an event, e.g. General or VIP. */
@Entity
@Table(name = "ticket_categories")
public class TicketCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    /** Where this ticket type is shown in the list (0 = first). Set by the organizer's order. */
    @Column(name = "sort_order", nullable = false)
    private int position;

    // ---- optional settings (null / false = not used) ----

    /** A short line under the name, e.g. "Includes a drink and merch". */
    @Column(name = "description", length = 200)
    private String description;

    /** Early bird etc.: this ticket can only be bought between saleStart and saleEnd. */
    @Column(name = "sale_start")
    private LocalDateTime saleStart;

    @Column(name = "sale_end")
    private LocalDateTime saleEnd;

    /** Most tickets of this type one person can buy in one booking (1 to 10). */
    @Column(name = "max_per_order")
    private Integer maxPerOrder;

    /** Paused: hidden from buyers and cannot be booked, but not deleted. */
    @Column(name = "paused", nullable = false)
    private boolean paused;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    public TicketCategory() {
    }

    public TicketCategory(String name, BigDecimal price, int capacity) {
        this.name = name;
        this.price = price;
        this.capacity = capacity;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getSaleStart() { return saleStart; }
    public void setSaleStart(LocalDateTime saleStart) { this.saleStart = saleStart; }
    public LocalDateTime getSaleEnd() { return saleEnd; }
    public void setSaleEnd(LocalDateTime saleEnd) { this.saleEnd = saleEnd; }
    public Integer getMaxPerOrder() { return maxPerOrder; }
    public void setMaxPerOrder(Integer maxPerOrder) { this.maxPerOrder = maxPerOrder; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }

    /** Can this ticket be bought right now? (not paused, and inside its sale dates if it has them) */
    public boolean isOnSale(LocalDateTime now) {
        return !paused && (saleStart == null || !now.isBefore(saleStart)) && (saleEnd == null || now.isBefore(saleEnd));
    }

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
}
