package com.eventsapp.arena;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Standing arena drawn by the organizer (Create event page → Tickets → Standing arena map).
 * layout (metres, the stage at the top end):
 *   { "width": 40, "depth": 50,
 *     "stage": { "width": 18, "depth": 8, "shape": "rect|round|thrust", "runway": { "width": 3, "length": 8 } },
 *     "zones": [ { "section": "Fan Pit", "label": "Fan Pit Left", "shape": "rect|ellipse", "x": 0, "y": 9.5, "w": 40, "h": 12 }, ... ],
 *     "objects": [ { "type": "bar|toilets|entrance|exit|merch|firstaid", "label": "Main bar", "x": 2, "y": 40, "w": 6, "h": 2.5 }, ... ] }
 * shape, label, runway and objects are optional (older drawings don't have them).
 * section = the name of one of the event's ticket types (a ticket type can have several areas). Standing tickets have no seats,
 * so booking works like any normal ticket; the drawing is only for the 3D view.
 */
public record ArenaMap(boolean enabled, JsonNode layout) {

    public static ArenaMap off() {
        return new ArenaMap(false, null);
    }
}
