package com.eventsapp.organizer.model;

import com.eventsapp.common.exception.ConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UNIT TEST - Event life cycle (state machine):
 * DRAFT -> PENDING_REVIEW -> PUBLISHED / REJECTED / REVISION_REQUIRED, and unpublish back to DRAFT.
 */
class EventLifecycleTest {

    @Test
    @DisplayName("A new event starts as DRAFT with automatic approval")
    void newEventIsDraft() {
        Event event = new Event();

        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
        assertThat(event.getApprovalMode()).isEqualTo(ApprovalMode.AUTOMATIC);
        assertThat(event.isEditable()).isTrue();
    }

    @Test
    @DisplayName("Submitting a draft sends it to the admin (PENDING_REVIEW) and saves the time")
    void submitDraft() {
        Event event = new Event();

        event.submit();

        assertThat(event.getStatus()).isEqualTo(EventStatus.PENDING_REVIEW);
        assertThat(event.getSubmittedAt()).isNotNull();
        assertThat(event.isEditable()).isFalse();
    }

    @Test
    @DisplayName("An event that needs revision can be submitted again")
    void resubmitAfterRevision() {
        Event event = new Event();
        event.setStatus(EventStatus.REVISION_REQUIRED);

        event.submit();

        assertThat(event.getStatus()).isEqualTo(EventStatus.PENDING_REVIEW);
    }

    @ParameterizedTest(name = "a {0} event cannot be submitted or edited")
    @EnumSource(value = EventStatus.class, names = {"PENDING_REVIEW", "PUBLISHED", "REJECTED", "CANCELLED"})
    void notEditableStatuses(EventStatus status) {
        Event event = new Event();
        event.setStatus(status);

        assertThat(event.isEditable()).isFalse();
        assertThatThrownBy(event::submit).isInstanceOf(ConflictException.class);
        assertThatThrownBy(event::requireEditable).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Publish sets PUBLISHED + publishedAt, unpublish returns it to DRAFT")
    void publishThenUnpublish() {
        Event event = new Event();

        event.publish();
        assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isNotNull();

        event.unpublish();
        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
        assertThat(event.getPublishedAt()).isNull();
    }

    @Test
    @DisplayName("Capacity = sum of the ticket category capacities")
    void sumTicketCapacity() {
        Event event = new Event();
        event.getTickets().add(new TicketCategory("General", new BigDecimal("100"), 150));
        event.getTickets().add(new TicketCategory("VIP", new BigDecimal("500"), 50));

        assertThat(event.sumTicketCapacity()).isEqualTo(200);
    }

    @Test
    @DisplayName("An event with no tickets has capacity 0 (boundary)")
    void noTicketsZeroCapacity() {
        assertThat(new Event().sumTicketCapacity()).isZero();
    }
}
