package com.eventsapp.arena;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates the arena_layouts table when the backend starts (only if it doesn't exist yet),
 * so nobody has to run SQL by hand on the hosted database (Railway).
 * One row per event that has a standing arena map; the drawing is stored as JSON text.
 */
@Component
public class ArenaSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ArenaSchema.class);

    private final JdbcTemplate jdbc;

    public ArenaSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS arena_layouts (
                        event_id     BIGINT   NOT NULL,
                        layout_json  TEXT     NOT NULL,
                        updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        PRIMARY KEY (event_id),
                        CONSTRAINT fk_arena_layouts_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE
                    )""");
        } catch (Exception ex) {
            log.error("Could not create the arena_layouts table. Arena maps will not be saved. {}", ex.getMessage());
        }
    }
}
