package com.eventsapp.seating;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.TicketSelection;
import com.eventsapp.registration.service.RegistrationService;
import com.eventsapp.seating.dto.SeatLayout;
import com.eventsapp.seating.dto.SeatMapResponse;
import com.eventsapp.seating.model.Seat;
import com.eventsapp.seating.model.SeatMap;
import com.eventsapp.seating.model.SeatRow;
import com.eventsapp.seating.repository.SeatMapRepository;
import com.eventsapp.seating.repository.SeatRepository;
import com.eventsapp.seating.repository.SeatRowRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.service.UserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Seat maps drawn by the organizer (theatre layout).
 *
 * Saving a drawing (organizer, while the event is a draft): the old seats are removed and the
 * seat map, its rows and one Seat per painted place are stored with the entities in seating.model.
 *
 * Life of a seat:  AVAILABLE --hold--> HELD (10 minutes, one person) --book--> BOOKED
 *                       ^                  |  time runs out / released            |
 *                       +------------------+  booking cancelled or rejected  <----+
 *
 * Every status change is ONE SQL UPDATE with the old status in its WHERE, so when two people
 * click the same seat at the same moment only one UPDATE changes a row: no double booking.
 */
@Service
public class SeatingService {

    /** How long a chosen seat stays reserved while the person pays / confirms. */
    public static final int HOLD_SECONDS = 600;
    /** Most seats one person can choose on one event. */
    public static final int MAX_SEATS = 10;
    public static final int MAX_ROWS = 40;
    public static final int MAX_COLS = 50;

    /** SQL: "this seat belongs to the seat map of event ?" */
    private static final String OF_EVENT =
            "seat_row_id IN (SELECT r.id FROM seat_rows r JOIN seat_maps m ON m.id = r.seat_map_id WHERE m.event_id = ?)";

    private final JdbcTemplate jdbc;
    private final EventRepository events;
    private final SeatMapRepository seatMaps;
    private final SeatRowRepository seatRows;
    private final SeatRepository seats;
    private final UserService users;
    private final RegistrationService registrations;

    public SeatingService(JdbcTemplate jdbc, EventRepository events, SeatMapRepository seatMaps,
                          SeatRowRepository seatRows, SeatRepository seats, UserService users,
                          RegistrationService registrations) {
        this.jdbc = jdbc;
        this.events = events;
        this.seatMaps = seatMaps;
        this.seatRows = seatRows;
        this.seats = seats;
        this.users = users;
        this.registrations = registrations;
    }

    // ---------- organizer: draw / load the hall ----------

    /** The drawing as the Create event page needs it, or "off". */
    @Transactional(readOnly = true)
    public SeatLayout layout(Long organizerId, Long eventId) {
        Event event = ownedEvent(organizerId, eventId);
        SeatMap map = seatMaps.findByEventId(eventId).orElse(null);
        if (map == null) {
            return SeatLayout.off();
        }
        List<TicketCategory> tickets = event.getTickets();
        Map<Long, Integer> sectionIndex = new HashMap<>();
        List<String> sections = new ArrayList<>();
        for (TicketCategory ticket : tickets) {
            sectionIndex.put(ticket.getId(), sections.size());
            sections.add(ticket.getName());
        }

        List<SeatRow> rows = seatRows.findBySeatMapIdOrderByRowIndex(map.getId());
        char[][] grid = new char[map.getRowCount()][map.getColumnCount()];
        for (char[] line : grid) {
            Arrays.fill(line, '.');
        }
        Map<Long, Integer> rowIndexById = new HashMap<>();
        List<Integer> aisleRows = new ArrayList<>();
        for (SeatRow row : rows) {
            rowIndexById.put(row.getId(), row.getRowIndex());
            if (row.isWalkway()) {
                aisleRows.add(row.getRowIndex());
            }
        }
        for (Seat seat : seats.findBySeatRowIdIn(rowIndexById.keySet())) {
            Integer section = sectionIndex.get(seat.getTicketCategoryId());
            if (section != null) {
                grid[rowIndexById.get(seat.getSeatRowId())][seat.getColumnIndex()] = Character.forDigit(section, 10);
            }
        }
        List<String> lines = new ArrayList<>();
        for (char[] line : grid) {
            lines.add(new String(line));
        }
        return new SeatLayout(true, map.getRowCount(), map.getColumnCount(), map.getColumnCount(),
                new ArrayList<>(new TreeSet<>(map.getWalkwayColumns())), aisleRows, sections, lines);
    }

    /**
     * Saves the drawing (only while the event can be edited: DRAFT / REVISION_REQUIRED).
     * Each section must have exactly as many painted seats as its ticket type's capacity
     * (the page keeps them equal for the organizer).
     */
    @Transactional
    public SeatLayout saveLayout(Long organizerId, Long eventId, SeatLayout request) {
        Event event = ownedEvent(organizerId, eventId);
        if (!event.isEditable()) {
            throw new ConflictException("The seat map can only be changed while the event is a draft or needs changes.");
        }
        // Start again from an empty hall (rows, walkways and seats go with it: ON DELETE CASCADE).
        jdbc.update("DELETE FROM seat_maps WHERE event_id = ?", eventId);
        if (request == null || !request.enabled()) {
            return SeatLayout.off();
        }

        SeatLayout drawing = request.grid() == null || request.grid().isEmpty()
                ? simpleLayout(event, request.seatsPerRow())
                : request;
        List<String> grid = drawing.grid();
        int rowCount = grid.size();
        int colCount = grid.get(0).length();
        if (rowCount > MAX_ROWS || colCount < 2 || colCount > MAX_COLS) {
            throw new BadRequestException("The seat map can have up to " + MAX_ROWS + " rows and " + MAX_COLS + " seats across.");
        }
        Set<Integer> aisleCols = new TreeSet<>(drawing.aisleCols() == null ? List.of() : drawing.aisleCols());
        Set<Integer> aisleRows = new TreeSet<>(drawing.aisleRows() == null ? List.of() : drawing.aisleRows());

        // section number in the drawing -> ticket type of this event (matched by name)
        Map<String, TicketCategory> byName = new HashMap<>();
        for (TicketCategory ticket : event.getTickets()) {
            byName.put(ticket.getName().trim().toLowerCase(), ticket);
        }
        List<TicketCategory> sections = new ArrayList<>();
        for (String name : drawing.sections() == null ? List.<String>of() : drawing.sections()) {
            TicketCategory ticket = byName.get(name == null ? "" : name.trim().toLowerCase());
            if (ticket == null) {
                throw new BadRequestException("The seat map uses a section \"" + name + "\" that is not a ticket type of this event.");
            }
            sections.add(ticket);
        }

        // check every place and count the seats of each section
        Map<Long, Integer> painted = new HashMap<>();
        for (int r = 0; r < rowCount; r++) {
            String line = grid.get(r);
            if (line.length() != colCount) {
                throw new BadRequestException("Every row of the seat map must have " + colCount + " places.");
            }
            for (int c = 0; c < colCount; c++) {
                char ch = line.charAt(c);
                if (ch == '.') {
                    continue;
                }
                int section = Character.digit(ch, 10);
                if (section < 0 || section >= sections.size()) {
                    throw new BadRequestException("The seat map has an unknown section at row " + (r + 1) + ", place " + (c + 1) + ".");
                }
                if (aisleRows.contains(r) || aisleCols.contains(c)) {
                    throw new BadRequestException("Walkways can't have seats (row " + (r + 1) + ", place " + (c + 1) + ").");
                }
                painted.merge(sections.get(section).getId(), 1, Integer::sum);
            }
        }
        for (TicketCategory ticket : event.getTickets()) {
            int count = painted.getOrDefault(ticket.getId(), 0);
            if (count != ticket.getCapacity()) {
                throw new BadRequestException("\"" + ticket.getName() + "\" has " + ticket.getCapacity()
                        + " tickets but " + count + " seats on the seat map. Paint exactly one seat per ticket.");
            }
        }

        // store: the map, its rows, then one seat per painted place
        SeatMap map = seatMaps.save(new SeatMap(eventId, rowCount, colCount, new ArrayList<>(aisleCols)));
        List<SeatRow> rows = new ArrayList<>();
        int letter = 0;
        for (int r = 0; r < rowCount; r++) {
            boolean walkway = aisleRows.contains(r);
            rows.add(new SeatRow(map.getId(), r, walkway ? null : rowLabel(++letter), walkway));
        }
        rows = seatRows.saveAll(rows);

        List<Seat> newSeats = new ArrayList<>();
        for (SeatRow row : rows) {
            String line = grid.get(row.getRowIndex());
            int number = 0;
            for (int c = 0; c < colCount; c++) {
                int section = Character.digit(line.charAt(c), 10);
                if (section >= 0) {
                    newSeats.add(new Seat(row.getId(), sections.get(section).getId(), c, ++number));
                }
            }
        }
        seats.saveAll(newSeats);
        return layout(organizerId, eventId);
    }

    /**
     * For pages that only send seatsPerRow: seatsPerRow seats in each row with a walkway in the middle,
     * the most expensive ticket type at the front, each ticket type starting on a new row.
     */
    private SeatLayout simpleLayout(Event event, Integer seatsPerRow) {
        int perRow = seatsPerRow == null ? 20 : Math.max(4, Math.min(MAX_COLS - 1, seatsPerRow));
        int half = (perRow + 1) / 2;
        int cols = perRow + 1;
        List<TicketCategory> ordered = sortedTickets(event);
        List<String> names = new ArrayList<>();
        List<String> grid = new ArrayList<>();
        for (int t = 0; t < ordered.size(); t++) {
            names.add(ordered.get(t).getName());
            int left = ordered.get(t).getCapacity();
            while (left > 0) {
                StringBuilder line = new StringBuilder();
                for (int c = 0; c < cols; c++) {
                    line.append(c != half && left-- > 0 ? Character.forDigit(t, 10) : '.');
                }
                grid.add(line.toString());
            }
        }
        if (grid.size() > MAX_ROWS) {
            throw new BadRequestException("Too many rows: use more seats per row.");
        }
        return new SeatLayout(true, grid.size(), cols, perRow, List.of(half), List.of(), names, grid);
    }

    // ---------- everyone: see the seats ----------

    /** userId is optional: when given, that person's own seats come back as "M" (held) or "Y" (booked). */
    @Transactional
    public SeatMapResponse seatMap(Long eventId, Long userId) {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        SeatMap map = seatMaps.findByEventId(eventId).orElse(null);
        if (map == null) {
            return SeatMapResponse.disabled(eventId);
        }
        cleanUp(eventId);

        List<SeatMapResponse.Zone> zones = sortedTickets(event).stream()
                .map(t -> new SeatMapResponse.Zone(t.getId(), t.getName(), t.getPrice()))
                .toList();
        List<String> rowLabels = seatRows.findBySeatMapIdOrderByRowIndex(map.getId()).stream()
                .map(row -> row.isWalkway() || row.getLabel() == null ? "" : row.getLabel())
                .toList();

        long me = userId == null ? -1 : userId;
        List<Object[]> list = new ArrayList<>();
        jdbc.query("""
                SELECT s.id, s.ticket_category_id, r.row_index, s.seat_number, s.status, s.held_by,
                       reg.user_id, s.column_index
                FROM seats s
                JOIN seat_rows r ON r.id = s.seat_row_id
                LEFT JOIN registrations reg ON reg.id = s.registration_id
                WHERE r.seat_map_id = ?
                ORDER BY r.row_index, s.column_index""", rs -> {
            String status = rs.getString("status");
            long heldBy = rs.getLong("held_by");
            long bookedBy = rs.getLong("user_id");
            String code = switch (status) {
                case "HELD" -> heldBy == me ? "M" : "H";
                case "BOOKED" -> bookedBy == me ? "Y" : "B";
                default -> "A";
            };
            list.add(new Object[] {rs.getLong("id"), rs.getLong("ticket_category_id"), rs.getInt("row_index"),
                    rs.getInt("seat_number"), code, rs.getInt("column_index")});
        }, map.getId());

        return new SeatMapResponse(eventId, true, map.getLayout(), map.getColumnCount(), map.getColumnCount(),
                HOLD_SECONDS, secondsLeft(eventId, me), zones, rowLabels, list);
    }

    // ---------- participant: hold, release, book ----------

    /** Adds seats to my 10-minute hold. All my seats share one timer (it starts with the first seat). */
    @Transactional
    public SeatMapResponse hold(Long userId, Long eventId, List<Long> seatIds) {
        users.requireRole(userId, Role.PARTICIPANT);
        publishedEventWithSeatMap(eventId);
        if (seatIds == null || seatIds.isEmpty()) {
            throw new BadRequestException("Choose at least one seat.");
        }
        cleanUp(eventId);

        Integer alreadyMine = jdbc.queryForObject(
                "SELECT COUNT(*) FROM seats WHERE " + OF_EVENT + " AND held_by = ? AND status = 'HELD'",
                Integer.class, eventId, userId);
        if (alreadyMine + seatIds.size() > MAX_SEATS) {
            throw new ConflictException("You can choose up to " + MAX_SEATS + " seats.");
        }

        Integer left = secondsLeft(eventId, userId);
        int seconds = left == null ? HOLD_SECONDS : left;
        for (Long seatId : seatIds) {
            int changed = jdbc.update("UPDATE seats "
                            + "SET status = 'HELD', held_by = ?, held_until = DATE_ADD(NOW(), INTERVAL ? SECOND) "
                            + "WHERE id = ? AND " + OF_EVENT
                            + " AND (status = 'AVAILABLE' OR (status = 'HELD' AND held_until < NOW()))",
                    userId, seconds, seatId, eventId);
            if (changed == 0) {
                // The whole request is undone (@Transactional), so no half-held selection stays behind.
                throw new ConflictException("Sorry, that seat was just taken. Please choose another one.");
            }
        }
        return seatMap(eventId, userId);
    }

    @Transactional
    public SeatMapResponse release(Long userId, Long eventId, List<Long> seatIds) {
        users.requireRole(userId, Role.PARTICIPANT);
        if (seatIds == null || seatIds.isEmpty()) {
            jdbc.update("UPDATE seats SET status = 'AVAILABLE', held_by = NULL, held_until = NULL WHERE "
                    + OF_EVENT + " AND held_by = ? AND status = 'HELD'", eventId, userId);
        } else {
            for (Long seatId : seatIds) {
                jdbc.update("UPDATE seats SET status = 'AVAILABLE', held_by = NULL, held_until = NULL WHERE id = ? AND "
                        + OF_EVENT + " AND held_by = ? AND status = 'HELD'", seatId, eventId, userId);
            }
        }
        return seatMap(eventId, userId);
    }

    /**
     * Turns my held seats into a normal booking (same rules, ticket code and notifications as
     * every other booking), then marks those seats BOOKED for that booking.
     */
    @Transactional
    public RegistrationResponse book(Long userId, Long eventId) {
        users.requireRole(userId, Role.PARTICIPANT);
        publishedEventWithSeatMap(eventId);
        cleanUp(eventId);

        Map<Long, Integer> perTicket = new LinkedHashMap<>();
        jdbc.query("SELECT ticket_category_id, COUNT(*) AS n FROM seats WHERE " + OF_EVENT
                        + " AND held_by = ? AND status = 'HELD' AND held_until >= NOW() GROUP BY ticket_category_id",
                rs -> {
                    perTicket.put(rs.getLong("ticket_category_id"), rs.getInt("n"));
                }, eventId, userId);
        if (perTicket.isEmpty()) {
            throw new ConflictException("Your seats are no longer held (the 10 minutes ran out). Please choose them again.");
        }

        List<TicketSelection> selections = perTicket.entrySet().stream()
                .map(e -> new TicketSelection(e.getKey(), e.getValue()))
                .toList();
        RegistrationResponse booking = registrations.register(userId, eventId, selections);

        jdbc.update("UPDATE seats SET status = 'BOOKED', registration_id = ?, held_by = NULL, held_until = NULL WHERE "
                + OF_EVENT + " AND held_by = ? AND status = 'HELD'", booking.id(), eventId, userId);
        return booking;
    }

    // ---------- housekeeping ----------

    /** Every 30 seconds: frees seats whose hold ran out or whose booking was cancelled/rejected. */
    @Scheduled(fixedDelay = 30_000)
    @Transactional
    public void cleanUpAll() {
        cleanUp(null);
    }

    private void cleanUp(Long eventId) {
        if (eventId == null) {
            jdbc.update("UPDATE seats SET status = 'AVAILABLE', held_by = NULL, held_until = NULL "
                    + "WHERE status = 'HELD' AND held_until < NOW()");
            jdbc.update("UPDATE seats s JOIN registrations reg ON reg.id = s.registration_id "
                    + "SET s.status = 'AVAILABLE', s.registration_id = NULL "
                    + "WHERE s.status = 'BOOKED' AND reg.status IN ('CANCELLED', 'REJECTED')");
            return;
        }
        jdbc.update("UPDATE seats SET status = 'AVAILABLE', held_by = NULL, held_until = NULL "
                + "WHERE status = 'HELD' AND held_until < NOW() AND " + OF_EVENT, eventId);
        jdbc.update("UPDATE seats s JOIN registrations reg ON reg.id = s.registration_id "
                + "SET s.status = 'AVAILABLE', s.registration_id = NULL "
                + "WHERE s.status = 'BOOKED' AND reg.status IN ('CANCELLED', 'REJECTED') AND reg.event_id = ?", eventId);
    }

    /** 1 -> A, 26 -> Z, 27 -> AA ... */
    static String rowLabel(int number) {
        StringBuilder label = new StringBuilder();
        int n = number;
        while (n > 0) {
            n--;
            label.insert(0, (char) ('A' + n % 26));
            n /= 26;
        }
        return label.toString();
    }

    private Integer secondsLeft(Long eventId, long userId) {
        return jdbc.queryForObject("SELECT MIN(TIMESTAMPDIFF(SECOND, NOW(), held_until)) FROM seats WHERE "
                        + OF_EVENT + " AND held_by = ? AND status = 'HELD' AND held_until >= NOW()",
                Integer.class, eventId, userId);
    }

    private List<TicketCategory> sortedTickets(Event event) {
        return event.getTickets().stream()
                .sorted(Comparator.comparing(TicketCategory::getPrice).reversed()
                        .thenComparing(TicketCategory::getId))
                .toList();
    }

    private Event ownedEvent(Long organizerId, Long eventId) {
        users.requireRole(organizerId, Role.ORGANIZER);
        return events.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }

    private Event publishedEventWithSeatMap(Long eventId) {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ConflictException("This event is not open for booking.");
        }
        if (!seatMaps.existsByEventId(eventId)) {
            throw new ConflictException("This event has no seat map.");
        }
        return event;
    }
}
