package com.eventsapp.organizer.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UNIT TEST - TicketCategory.isOnSale(now): paused flag and the optional sale window (early bird).
 * Uses boundary values: exactly at saleStart (on sale) and exactly at saleEnd (not on sale).
 */
class TicketCategoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 12, 0);

    private TicketCategory ticket;

    @BeforeEach
    void setUp() {
        ticket = new TicketCategory("Early bird", new BigDecimal("75.00"), 100);
    }

    @Test
    @DisplayName("The constructor keeps name, price and capacity")
    void constructorKeepsValues() {
        assertThat(ticket.getName()).isEqualTo("Early bird");
        assertThat(ticket.getPrice()).isEqualByComparingTo("75");
        assertThat(ticket.getCapacity()).isEqualTo(100);
        assertThat(ticket.isPaused()).isFalse();
    }

    @Test
    @DisplayName("No sale dates and not paused = always on sale")
    void noWindowOnSale() {
        assertThat(ticket.isOnSale(NOW)).isTrue();
    }

    @Test
    @DisplayName("A paused ticket is never on sale")
    void pausedNotOnSale() {
        ticket.setPaused(true);

        assertThat(ticket.isOnSale(NOW)).isFalse();
    }

    @Test
    @DisplayName("Before the sale starts it is not on sale")
    void beforeSaleStart() {
        ticket.setSaleStart(NOW.plusMinutes(1));

        assertThat(ticket.isOnSale(NOW)).isFalse();
    }

    @Test
    @DisplayName("Exactly at saleStart it is on sale (boundary)")
    void atSaleStart() {
        ticket.setSaleStart(NOW);

        assertThat(ticket.isOnSale(NOW)).isTrue();
    }

    @Test
    @DisplayName("Exactly at saleEnd it is no longer on sale (boundary)")
    void atSaleEnd() {
        ticket.setSaleEnd(NOW);

        assertThat(ticket.isOnSale(NOW)).isFalse();
    }

    @Test
    @DisplayName("Inside the sale window it is on sale")
    void insideWindow() {
        ticket.setSaleStart(NOW.minusDays(1));
        ticket.setSaleEnd(NOW.plusDays(1));

        assertThat(ticket.isOnSale(NOW)).isTrue();
    }
}
