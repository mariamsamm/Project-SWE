package com.eventsapp.registration.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** Table "registration_items": how many tickets of one type a booking has (and the price at booking time). */
@Embeddable
public class RegistrationItem {

    @Column(name = "ticket_category_id", nullable = false)
    private Long ticketCategoryId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    public RegistrationItem() {
    }

    public RegistrationItem(Long ticketCategoryId, int quantity, BigDecimal unitPrice) {
        this.ticketCategoryId = ticketCategoryId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public Long getTicketCategoryId() { return ticketCategoryId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
}
