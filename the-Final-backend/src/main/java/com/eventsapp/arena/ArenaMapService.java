package com.eventsapp.arena;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Saves and loads the standing arena drawing of an event (see ArenaMap). */
@Service
public class ArenaMapService {

    private static final int MAX_JSON = 60_000; // characters (the column is TEXT, up to 65 535)
    private static final int MAX_ZONES = 60;
    private static final int MAX_OBJECTS = 80; // bars, toilets, entrances, exits, merch, first aid
    private static final int MAX_LABEL = 40;
    private static final Set<String> STAGE_SHAPES = Set.of("rect", "round", "thrust");
    private static final Set<String> ZONE_SHAPES = Set.of("rect", "ellipse");
    private static final Set<String> OBJECT_TYPES = Set.of("bar", "toilets", "entrance", "exit", "merch", "firstaid");

    private final JdbcTemplate jdbc;
    private final EventRepository events;
    private final UserService users;
    private final ObjectMapper json;

    public ArenaMapService(JdbcTemplate jdbc, EventRepository events, UserService users, ObjectMapper json) {
        this.jdbc = jdbc;
        this.events = events;
        this.users = users;
        this.json = json;
    }

    /** For the event page (everyone). */
    @Transactional(readOnly = true)
    public ArenaMap forEvent(Long eventId) {
        if (!events.existsById(eventId)) {
            throw new ResourceNotFoundException("Event " + eventId + " was not found.");
        }
        return load(eventId);
    }

    /** For the organizer's Create event page. */
    @Transactional(readOnly = true)
    public ArenaMap forOrganizer(Long organizerId, Long eventId) {
        ownedEvent(organizerId, eventId);
        return load(eventId);
    }

    /** The organizer's arenas of all his events, newest first, so one can be reused for a new event. */
    @Transactional(readOnly = true)
    public List<ArenaMapSummary> listForOrganizer(Long organizerId) {
        users.requireRole(organizerId, Role.ORGANIZER);
        return jdbc.query("""
                SELECT e.id, e.name, e.start_date_time, a.layout_json
                FROM arena_layouts a JOIN events e ON e.id = a.event_id
                WHERE e.organizer_id = ?
                ORDER BY e.start_date_time DESC
                LIMIT 50
                """, (row, i) -> {
            try {
                Timestamp start = row.getTimestamp("start_date_time");
                return new ArenaMapSummary(row.getLong("id"), row.getString("name"),
                        start == null ? null : start.toLocalDateTime(), json.readTree(row.getString("layout_json")));
            } catch (Exception ex) {
                return null; // a broken drawing is simply not offered
            }
        }, organizerId).stream().filter(Objects::nonNull).toList();
    }

    /** Saves the drawing (only while the event can be edited). enabled = false removes it. */
    @Transactional
    public ArenaMap save(Long organizerId, Long eventId, ArenaMap request) {
        Event event = ownedEvent(organizerId, eventId);
        if (!event.isEditable()) {
            throw new ConflictException("The arena map can only be changed while the event is a draft or needs changes.");
        }
        if (request == null || !request.enabled()) {
            jdbc.update("DELETE FROM arena_layouts WHERE event_id = ?", eventId);
            return ArenaMap.off();
        }

        JsonNode layout = request.layout();
        check(layout);
        String text = layout.toString();
        if (text.length() > MAX_JSON) {
            throw new BadRequestException("The arena map is too big.");
        }
        jdbc.update("""
                INSERT INTO arena_layouts (event_id, layout_json) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE layout_json = VALUES(layout_json)
                """, eventId, text);
        return load(eventId);
    }

    /** The drawing must have a size, a stage and a list of areas with numbers. */
    private void check(JsonNode layout) {
        if (layout == null || !layout.isObject()
                || !layout.path("width").isNumber() || !layout.path("depth").isNumber()
                || !layout.path("stage").path("width").isNumber() || !layout.path("stage").path("depth").isNumber()
                || !layout.path("zones").isArray()) {
            throw new BadRequestException("The arena map needs width, depth, stage { width, depth } and zones.");
        }
        if (layout.path("zones").size() > MAX_ZONES) {
            throw new BadRequestException("The arena map can have up to " + MAX_ZONES + " areas.");
        }
        for (JsonNode zone : layout.path("zones")) {
            for (String field : List.of("x", "y", "w", "h")) {
                if (!zone.path(field).isNumber()) {
                    throw new BadRequestException("Every area of the arena map needs x, y, w and h.");
                }
            }
            if (!zone.path("section").isTextual()) {
                throw new BadRequestException("Every area of the arena map needs the name of its ticket type.");
            }
            checkText(zone, "shape", ZONE_SHAPES, "An area can only be rect or ellipse.");
            checkLabel(zone);
        }

        // optional: stage shape (and runway) and venue objects
        JsonNode stage = layout.path("stage");
        checkText(stage, "shape", STAGE_SHAPES, "The stage shape can only be rect, round or thrust.");
        if (stage.has("runway") && (!stage.path("runway").path("width").isNumber()
                || !stage.path("runway").path("length").isNumber())) {
            throw new BadRequestException("The stage runway needs width and length.");
        }
        JsonNode objects = layout.path("objects");
        if (objects.isMissingNode() || objects.isNull()) {
            return;
        }
        if (!objects.isArray() || objects.size() > MAX_OBJECTS) {
            throw new BadRequestException("The arena map can have up to " + MAX_OBJECTS + " venue objects.");
        }
        for (JsonNode object : objects) {
            for (String field : List.of("x", "y", "w", "h")) {
                if (!object.path(field).isNumber()) {
                    throw new BadRequestException("Every venue object needs x, y, w and h.");
                }
            }
            if (!OBJECT_TYPES.contains(object.path("type").asText(""))) {
                throw new BadRequestException("Venue objects can be: bar, toilets, entrance, exit, merch, firstaid.");
            }
            checkLabel(object);
        }
    }

    /** A field that is optional, but when it is there it must be one of the allowed words. */
    private static void checkText(JsonNode node, String field, Set<String> allowed, String message) {
        if (node.has(field) && !allowed.contains(node.path(field).asText(""))) {
            throw new BadRequestException(message);
        }
    }

    /** The optional own name of an area or object ("Golden Circle Left"). */
    private static void checkLabel(JsonNode node) {
        if (node.has("label") && (!node.path("label").isTextual() || node.path("label").asText().length() > MAX_LABEL)) {
            throw new BadRequestException("Names of areas and objects can be up to " + MAX_LABEL + " characters.");
        }
    }

    private ArenaMap load(Long eventId) {
        List<String> rows = jdbc.queryForList(
                "SELECT layout_json FROM arena_layouts WHERE event_id = ?", String.class, eventId);
        if (rows.isEmpty()) {
            return ArenaMap.off();
        }
        try {
            return new ArenaMap(true, json.readTree(rows.get(0)));
        } catch (Exception ex) {
            return ArenaMap.off();
        }
    }

    private Event ownedEvent(Long organizerId, Long eventId) {
        users.requireRole(organizerId, Role.ORGANIZER);
        return events.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }
}
