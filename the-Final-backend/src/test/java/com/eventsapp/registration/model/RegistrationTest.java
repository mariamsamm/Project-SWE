package com.eventsapp.registration.model;

import com.eventsapp.common.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UNIT TEST - Registration (booking) life cycle:
 * PENDING -> CONFIRMED / REJECTED, cancel, and check-in at the door (only once).
 */
class RegistrationTest {

    private Registration reg;

    @BeforeEach
    void setUp() {
        reg = new Registration(1L, 20L);
        reg.addItem(new RegistrationItem(11L, 2, new BigDecimal("100.00")));
    }

    @Test
    @DisplayName("A new booking is PENDING and keeps its items")
    void newBookingIsPending() {
        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        assertThat(reg.getItems()).hasSize(1);
        assertThat(reg.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    @DisplayName("Confirm by the organizer saves who decided and when")
    void confirmByOrganizer() {
        reg.confirm(7L);

        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(reg.getDecidedBy()).isEqualTo(7L);
        assertThat(reg.getDecidedAt()).isNotNull();
    }

    @Test
    @DisplayName("Automatic confirmation has no decider (null)")
    void automaticConfirm() {
        reg.confirm(null);

        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(reg.getDecidedBy()).isNull();
    }

    @Test
    @DisplayName("A confirmed booking cannot be confirmed or rejected again")
    void decideOnlyOnce() {
        reg.confirm(7L);

        assertThatThrownBy(() -> reg.confirm(7L)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> reg.reject(7L)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Reject moves PENDING to REJECTED")
    void reject() {
        reg.reject(7L);

        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
    }

    @Test
    @DisplayName("Check-in works once on a confirmed ticket")
    void checkInOnce() {
        reg.confirm(null);

        reg.checkIn(7L);

        assertThat(reg.getCheckedInAt()).isNotNull();
        assertThat(reg.getCheckedInBy()).isEqualTo(7L);
    }

    @Test
    @DisplayName("Scanning the same ticket twice is refused")
    void checkInTwice() {
        reg.confirm(null);
        reg.checkIn(7L);

        assertThatThrownBy(() -> reg.checkIn(7L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already used");
    }

    @Test
    @DisplayName("A pending ticket cannot be checked in")
    void checkInPending() {
        assertThatThrownBy(() -> reg.checkIn(7L)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("A confirmed booking can be cancelled, but not after it was used")
    void cancelRules() {
        reg.confirm(null);
        reg.cancel();
        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.CANCELLED);

        Registration used = new Registration(1L, 21L);
        used.confirm(null);
        used.checkIn(7L);
        assertThatThrownBy(used::cancel).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("A rejected booking cannot be cancelled")
    void cancelRejected() {
        reg.reject(7L);

        assertThatThrownBy(reg::cancel).isInstanceOf(ConflictException.class);
    }
}
