package com.eventsapp.seating;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.TicketSelection;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.service.RegistrationService;
import com.eventsapp.seating.dto.SeatLayout;
import com.eventsapp.seating.dto.SeatMapResponse;
import com.eventsapp.seating.model.Seat;
import com.eventsapp.seating.model.SeatMap;
import com.eventsapp.seating.model.SeatRow;
import com.eventsapp.seating.repository.SeatMapRepository;
import com.eventsapp.seating.repository.SeatRepository;
import com.eventsapp.seating.repository.SeatRowRepository;
import com.eventsapp.testsupport.FakeJdbc;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked) - the theatre seat map: saving the organizer's drawing,
 * the 10-minute hold, and turning held seats into a booking.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SeatingServiceTest {

    private static final Long ORGANIZER_ID = 7L;
    private static final Long PARTICIPANT_ID = 20L;
    private static final Long EVENT_ID = 1L;
    private static final Long GENERAL_ID = 11L;
    private static final Long VIP_ID = 12L;

    @Mock EventRepository events;
    @Mock SeatMapRepository seatMaps;
    @Mock SeatRowRepository seatRows;
    @Mock SeatRepository seats;
    @Mock UserService users;
    @Mock RegistrationService registrations;

    private final FakeJdbc jdbc = new FakeJdbc();
    private final List<SeatRow> savedRows = new ArrayList<>();
    private final List<Seat> savedSeats = new ArrayList<>();
    private SeatMap savedMap;
    private SeatingService service;
    private Event event;

    /** An event with 4 General and 2 VIP tickets. */
    @BeforeEach
    void setUp() {
        service = new SeatingService(jdbc, events, seatMaps, seatRows, seats, users, registrations);

        event = new Event();
        ReflectionTestUtils.setField(event, "id", EVENT_ID);
        event.setOrganizerId(ORGANIZER_ID);
        event.getTickets().add(ticket(GENERAL_ID, "General", "150", 4));
        event.getTickets().add(ticket(VIP_ID, "VIP", "400", 2));
        when(events.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(events.findByIdAndOrganizerId(EVENT_ID, ORGANIZER_ID)).thenReturn(Optional.of(event));

        // the repositories remember what was saved, like a small database
        when(seatMaps.save(any())).thenAnswer(call -> {
            SeatMap map = call.getArgument(0);
            ReflectionTestUtils.setField(map, "id", 5L);
            savedMap = map;
            return map;
        });
        when(seatMaps.findByEventId(EVENT_ID)).thenAnswer(call -> Optional.ofNullable(savedMap));
        when(seatRows.saveAll(any())).thenAnswer(call -> {
            List<SeatRow> rows = call.getArgument(0);
            for (SeatRow row : rows) {
                ReflectionTestUtils.setField(row, "id", 100L + row.getRowIndex());
            }
            savedRows.addAll(rows);
            return rows;
        });
        when(seats.saveAll(any())).thenAnswer(call -> {
            List<Seat> newSeats = call.getArgument(0);
            savedSeats.addAll(newSeats);
            return newSeats;
        });
        when(seatRows.findBySeatMapIdOrderByRowIndex(5L)).thenReturn(savedRows);
        when(seats.findBySeatRowIdIn(any())).thenReturn(savedSeats);

        jdbc.answer("SELECT COUNT(*) FROM seats", 0); // nobody holds a seat yet
    }

    private static TicketCategory ticket(Long id, String name, String price, int capacity) {
        TicketCategory ticket = new TicketCategory(name, new BigDecimal(price), capacity);
        ReflectionTestUtils.setField(ticket, "id", id);
        return ticket;
    }

    /** 0 = VIP, 1 = General, . = no seat. */
    private static SeatLayout drawing(List<Integer> aisleCols, List<Integer> aisleRows, String... grid) {
        return new SeatLayout(true, null, null, null, aisleCols, aisleRows, List.of("VIP", "General"), List.of(grid));
    }

    private void publishWithSeatMap() {
        event.setStatus(EventStatus.PUBLISHED);
        savedMap = new SeatMap(EVENT_ID, 1, 6, List.of());
        ReflectionTestUtils.setField(savedMap, "id", 5L);
        when(seatMaps.existsByEventId(EVENT_ID)).thenReturn(true);
    }

    // ---------- the organizer's drawing ----------

    @Test
    @DisplayName("Saving a drawing makes one seat per painted place; walkway rows get no letter")
    void saveDrawing() {
        SeatLayout saved = service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(1), List.of(1), "0.0", "...", "1.1", "1.1"));

        assertThat(savedRows.stream().map(SeatRow::getLabel).toList()).isEqualTo(Arrays.asList("A", null, "B", "C"));
        assertThat(savedSeats).hasSize(6);
        assertThat(savedSeats.stream().filter(seat -> seat.getTicketCategoryId().equals(VIP_ID)).count()).isEqualTo(2);
        assertThat(savedSeats.get(1).getSeatNumber()).isEqualTo(2);  // seat A2 ...
        assertThat(savedSeats.get(1).getColumnIndex()).isEqualTo(2); // ... is after the walkway
        assertThat(saved.enabled()).isTrue();
        assertThat(saved.aisleRows()).isEqualTo(List.of(1));
    }

    @Test
    @DisplayName("The drawing can't change after the event is published (409), and the old seats stay")
    void lockedAfterPublishing() {
        event.setStatus(EventStatus.PUBLISHED);

        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID, SeatLayout.off()))
                .isInstanceOf(ConflictException.class);
        assertThat(jdbc.updates("DELETE FROM seat_maps")).isEmpty();
    }

    @Test
    @DisplayName("Turning the seat map off removes it")
    void turnOff() {
        assertThat(service.saveLayout(ORGANIZER_ID, EVENT_ID, SeatLayout.off()).enabled()).isFalse();
        assertThat(jdbc.updates("DELETE FROM seat_maps")).hasSize(1);
        verify(seatMaps, never()).save(any());
    }

    @Test
    @DisplayName("One seat too few for a ticket type is refused")
    void seatsMustMatchTickets() {
        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(), List.of(), "00", "11", "1.")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("\"General\" has 4 tickets but 3 seats");
    }

    @Test
    @DisplayName("A seat on a walkway is refused")
    void seatOnWalkway() {
        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(0), List.of(), "00", "11", "11")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Walkways can't have seats");
    }

    @Test
    @DisplayName("Rows of different lengths and unknown sections are refused")
    void brokenDrawing() {
        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(), List.of(), "00", "1111")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Every row");
        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(), List.of(), "05")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("unknown section");
    }

    @Test
    @DisplayName("Boundary: 40 rows are accepted, 41 are refused")
    void rowLimit() {
        List<String> grid = new ArrayList<>(List.of("00", "11", "11"));
        grid.addAll(Collections.nCopies(37, ".."));
        assertThat(service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(), List.of(), grid.toArray(String[]::new))).rows()).isEqualTo(40);

        grid.add("..");
        assertThatThrownBy(() -> service.saveLayout(ORGANIZER_ID, EVENT_ID,
                drawing(List.of(), List.of(), grid.toArray(String[]::new))))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("up to 40 rows");
    }

    @Test
    @DisplayName("Without a drawing, the most expensive tickets get the front row")
    void simpleHall() {
        SeatLayout saved = service.saveLayout(ORGANIZER_ID, EVENT_ID,
                new SeatLayout(true, null, null, 4, null, null, null, null));

        assertThat(savedSeats.get(0).getTicketCategoryId()).isEqualTo(VIP_ID);
        assertThat(saved.rows()).isEqualTo(2);
        assertThat(savedSeats).hasSize(6);
    }

    @Test
    @DisplayName("Row letters: 1 = A, 26 = Z, 27 = AA")
    void rowLetters() {
        assertThat(SeatingService.rowLabel(1)).isEqualTo("A");
        assertThat(SeatingService.rowLabel(26)).isEqualTo("Z");
        assertThat(SeatingService.rowLabel(27)).isEqualTo("AA");
    }

    // ---------- the seats everyone sees ----------

    @Test
    @DisplayName("I see my own seats as M / Y and other people's as H / B, never who they are")
    void seatCodes() {
        publishWithSeatMap();
        jdbc.answer("SELECT s.id, s.ticket_category_id", List.of(
                seatRow(1, "AVAILABLE", null, null), seatRow(2, "HELD", PARTICIPANT_ID, null),
                seatRow(3, "HELD", 99L, null), seatRow(4, "BOOKED", null, PARTICIPANT_ID),
                seatRow(5, "BOOKED", null, 99L)));

        SeatMapResponse map = service.seatMap(EVENT_ID, PARTICIPANT_ID);

        assertThat(map.seats().stream().map(seat -> (String) seat[4]).toList())
                .isEqualTo(List.of("A", "M", "H", "Y", "B"));
    }

    private static Map<String, Object> seatRow(int id, String status, Long heldBy, Long bookedBy) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("ticket_category_id", GENERAL_ID);
        row.put("row_index", 0);
        row.put("seat_number", id);
        row.put("column_index", id - 1);
        row.put("status", status);
        row.put("held_by", heldBy);
        row.put("user_id", bookedBy);
        return row;
    }

    // ---------- the 10-minute hold ----------

    @Test
    @DisplayName("Choosing the first seat holds it for me for 600 seconds")
    void holdSeat() {
        publishWithSeatMap();

        service.hold(PARTICIPANT_ID, EVENT_ID, List.of(501L));

        List<FakeJdbc.Call> holds = jdbc.updates("SET status = 'HELD'");
        assertThat(holds).hasSize(1);
        assertThat(holds.get(0).args()).isEqualTo(List.of(PARTICIPANT_ID, 600, 501L, EVENT_ID));
    }

    @Test
    @DisplayName("A second seat shares the first seat's timer (it doesn't restart)")
    void sharedTimer() {
        publishWithSeatMap();
        jdbc.answer("TIMESTAMPDIFF", 240);

        service.hold(PARTICIPANT_ID, EVENT_ID, List.of(502L));

        assertThat(jdbc.updates("SET status = 'HELD'").get(0).args().get(1)).isEqualTo(240);
    }

    @Test
    @DisplayName("Two people click the same seat: the second one gets 409, no double booking")
    void seatJustTaken() {
        publishWithSeatMap();
        jdbc.answer("SET status = 'HELD'", 0); // the UPDATE changed no row: someone was faster

        assertThatThrownBy(() -> service.hold(PARTICIPANT_ID, EVENT_ID, List.of(501L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("just taken");
    }

    @Test
    @DisplayName("Boundary: 10 seats can be held, the 11th is refused")
    void tenSeats() {
        publishWithSeatMap();
        List<Long> ten = LongStream.rangeClosed(1, 10).boxed().toList();
        service.hold(PARTICIPANT_ID, EVENT_ID, ten);
        assertThat(jdbc.updates("SET status = 'HELD'")).hasSize(10);

        jdbc.answer("SELECT COUNT(*) FROM seats", 10); // now 10 are mine
        assertThatThrownBy(() -> service.hold(PARTICIPANT_ID, EVENT_ID, List.of(11L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("up to 10 seats");
    }

    @Test
    @DisplayName("No seats chosen, or an event that isn't published, is refused")
    void holdRefused() {
        publishWithSeatMap();
        assertThatThrownBy(() -> service.hold(PARTICIPANT_ID, EVENT_ID, List.of()))
                .isInstanceOf(BadRequestException.class);

        event.setStatus(EventStatus.DRAFT);
        assertThatThrownBy(() -> service.hold(PARTICIPANT_ID, EVENT_ID, List.of(501L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("not open for booking");
    }

    // ---------- booking ----------

    @Test
    @DisplayName("Booking turns my held seats into one booking and marks them BOOKED")
    void bookSeats() {
        publishWithSeatMap();
        jdbc.answer("GROUP BY ticket_category_id", List.of(Map.of("ticket_category_id", VIP_ID, "n", 2)));
        List<TicketSelection> twoVip = List.of(new TicketSelection(VIP_ID, 2));
        when(registrations.register(PARTICIPANT_ID, EVENT_ID, twoVip)).thenReturn(new RegistrationResponse(
                9L, EVENT_ID, "Cairo Jazz Night", PARTICIPANT_ID, "Layla Shaheen", "layla@eventhub.com",
                RegistrationStatus.CONFIRMED, "EH-3F2A-91C0", new BigDecimal("800"), List.of(), null, null, null));

        assertThat(service.book(PARTICIPANT_ID, EVENT_ID).id()).isEqualTo(9L);

        assertThat(jdbc.updates("SET status = 'BOOKED'").get(0).args())
                .isEqualTo(List.of(9L, EVENT_ID, PARTICIPANT_ID));
    }

    @Test
    @DisplayName("Booking after the 10 minutes ran out is refused and nothing is booked")
    void holdRanOut() {
        publishWithSeatMap();

        assertThatThrownBy(() -> service.book(PARTICIPANT_ID, EVENT_ID))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("no longer held");
        verify(registrations, never()).register(any(), any(), any());
        assertThat(jdbc.updates("SET status = 'BOOKED'")).isEmpty();
    }
}
