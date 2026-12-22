package com.eventsapp.arena;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.testsupport.FakeJdbc;
import com.eventsapp.user.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked) - the standing arena map: which drawings are accepted,
 * who can change them, and what the event page gets back.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ArenaMapServiceTest {

    private static final Long ORGANIZER_ID = 7L;
    private static final Long EVENT_ID = 1L;
    private static final String ZONE = "{\"section\":\"Fan Pit\",\"x\":0,\"y\":10,\"w\":40,\"h\":12}";

    @Mock EventRepository events;
    @Mock UserService users;

    private final FakeJdbc jdbc = new FakeJdbc();
    private final ObjectMapper json = new ObjectMapper();
    private ArenaMapService service;
    private Event event;

    @BeforeEach
    void setUp() {
        service = new ArenaMapService(jdbc, events, users, json);
        event = new Event();
        when(events.existsById(EVENT_ID)).thenReturn(true);
        when(events.findByIdAndOrganizerId(EVENT_ID, ORGANIZER_ID)).thenReturn(Optional.of(event));
    }

    private JsonNode layout(String stage, String zones, String more) {
        try {
            return json.readTree("{\"width\":40,\"depth\":50,\"stage\":" + stage + ",\"zones\":[" + zones + "]" + more + "}");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode layoutWithZones(String zones) {
        return layout("{\"width\":18,\"depth\":8}", zones, "");
    }

    private ArenaMap save(JsonNode layout) {
        return service.save(ORGANIZER_ID, EVENT_ID, new ArenaMap(true, layout));
    }

    private void assertRefused(JsonNode layout, String message) {
        assertThatThrownBy(() -> save(layout))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining(message);
        assertThat(jdbc.updates("INSERT INTO arena_layouts")).isEmpty();
    }

    @Test
    @DisplayName("A correct drawing is saved and comes back the same")
    void saveArena() {
        JsonNode drawing = layoutWithZones(ZONE);
        jdbc.answer("SELECT layout_json FROM arena_layouts", List.of(drawing.toString()));

        ArenaMap saved = save(drawing);

        assertThat(jdbc.updates("INSERT INTO arena_layouts").get(0).args())
                .isEqualTo(List.of(EVENT_ID, drawing.toString()));
        assertThat(saved.enabled()).isTrue();
        assertThat(saved.layout().path("zones").get(0).path("section").asText()).isEqualTo("Fan Pit");
    }

    @Test
    @DisplayName("One ticket type can have several areas")
    void sameTicketTwoAreas() {
        save(layoutWithZones(ZONE + "," + ZONE));

        assertThat(jdbc.updates("INSERT INTO arena_layouts")).hasSize(1);
    }

    @Test
    @DisplayName("The arena can't change after the event is published (409)")
    void lockedAfterPublishing() {
        event.setStatus(EventStatus.PUBLISHED);

        assertThatThrownBy(() -> save(layoutWithZones(ZONE))).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Another organizer's event is not found (404)")
    void notMyEvent() {
        when(events.findByIdAndOrganizerId(EVENT_ID, 8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.save(8L, EVENT_ID, ArenaMap.off()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Turning the arena off deletes the drawing")
    void turnOff() {
        assertThat(service.save(ORGANIZER_ID, EVENT_ID, ArenaMap.off()).enabled()).isFalse();
        assertThat(jdbc.updates("DELETE FROM arena_layouts")).hasSize(1);
    }

    @Test
    @DisplayName("A drawing with no stage size, or an area without a size or ticket type, is refused")
    void missingParts() {
        assertRefused(layout("{}", ZONE, ""), "needs width, depth, stage");
        assertRefused(layoutWithZones("{\"section\":\"Fan Pit\",\"x\":0,\"y\":10}"), "needs x, y, w and h");
        assertRefused(layoutWithZones("{\"x\":0,\"y\":10,\"w\":4,\"h\":4}"), "name of its ticket type");
    }

    @Test
    @DisplayName("Unknown area shapes, stage shapes and venue objects are refused")
    void unknownWords() {
        assertRefused(layoutWithZones(ZONE.replace("}", ",\"shape\":\"star\"}")), "rect or ellipse");
        assertRefused(layout("{\"width\":18,\"depth\":8,\"shape\":\"star\"}", ZONE, ""), "rect, round or thrust");
        assertRefused(layout("{\"width\":18,\"depth\":8}", ZONE,
                ",\"objects\":[{\"type\":\"pool\",\"x\":1,\"y\":1,\"w\":1,\"h\":1}]"), "Venue objects can be");
    }

    @Test
    @DisplayName("Boundary: 60 areas are accepted, 61 are refused")
    void areaLimit() {
        assertRefused(layoutWithZones(String.join(",", Collections.nCopies(61, ZONE))), "up to 60 areas");

        save(layoutWithZones(String.join(",", Collections.nCopies(60, ZONE))));
        assertThat(jdbc.updates("INSERT INTO arena_layouts")).hasSize(1);
    }

    @Test
    @DisplayName("Boundary: a name of 40 characters is accepted, 41 is refused")
    void nameLimit() {
        assertRefused(layoutWithZones(ZONE.replace("}", ",\"label\":\"" + "a".repeat(41) + "\"}")), "up to 40 characters");

        save(layoutWithZones(ZONE.replace("}", ",\"label\":\"" + "a".repeat(40) + "\"}")));
        assertThat(jdbc.updates("INSERT INTO arena_layouts")).hasSize(1);
    }

    @Test
    @DisplayName("The event page gets \"off\" when there is no arena or the saved drawing is broken")
    void noArena() {
        assertThat(service.forEvent(EVENT_ID).enabled()).isFalse();

        jdbc.answer("SELECT layout_json FROM arena_layouts", List.of("{broken"));
        assertThat(service.forEvent(EVENT_ID).enabled()).isFalse();
    }

    @Test
    @DisplayName("An event that doesn't exist gives 404")
    void unknownEvent() {
        assertThatThrownBy(() -> service.forEvent(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("The list of arenas to reuse skips a broken drawing")
    void reuseList() {
        jdbc.answer("FROM arena_layouts a JOIN events", List.of(
                Map.of("id", 1L, "name", "Rock Night", "layout_json", "{\"width\":40}"),
                Map.of("id", 2L, "name", "Old Night", "layout_json", "{broken")));

        List<ArenaMapSummary> arenas = service.listForOrganizer(ORGANIZER_ID);

        assertThat(arenas).hasSize(1);
        assertThat(arenas.get(0).eventName()).isEqualTo("Rock Night");
    }
}
