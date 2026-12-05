package com.eventsapp.seating;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates the seat map tables when the backend starts (only if they don't exist yet),
 * so nobody has to run SQL by hand on the hosted database (Railway).
 * The same tables are in database/eventhub_database.sql for a fresh local database.
 *
 *   seat_maps              1 per event: grid size of the hall the organizer drew
 *   seat_walkway_columns   which grid columns are walkways
 *   seat_rows              rows of the hall (A, B, C ... or a walkway row)
 *   seats                  one chair: its row, section (ticket type), place in the grid and status
 */
@Component
public class SeatingSchema implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public SeatingSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        dropFirstTestVersion();

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS seat_maps (
                    id            BIGINT      NOT NULL AUTO_INCREMENT,
                    event_id      BIGINT      NOT NULL,
                    layout        VARCHAR(20) NOT NULL DEFAULT 'THEATRE',
                    row_count     INT         NOT NULL,
                    column_count  INT         NOT NULL,
                    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (id),
                    UNIQUE KEY uk_seat_maps_event (event_id),
                    CONSTRAINT fk_seat_maps_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
                    CONSTRAINT chk_seat_maps_size CHECK (row_count BETWEEN 1 AND 40 AND column_count BETWEEN 2 AND 50)
                )""");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS seat_walkway_columns (
                    seat_map_id   BIGINT NOT NULL,
                    column_index  INT    NOT NULL,
                    PRIMARY KEY (seat_map_id, column_index),
                    CONSTRAINT fk_walkway_columns_map FOREIGN KEY (seat_map_id) REFERENCES seat_maps (id) ON DELETE CASCADE
                )""");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS seat_rows (
                    id           BIGINT     NOT NULL AUTO_INCREMENT,
                    seat_map_id  BIGINT     NOT NULL,
                    row_index    INT        NOT NULL,
                    label        VARCHAR(4) NULL,
                    is_walkway   BOOLEAN    NOT NULL DEFAULT FALSE,
                    PRIMARY KEY (id),
                    UNIQUE KEY uk_seat_rows_place (seat_map_id, row_index),
                    CONSTRAINT fk_seat_rows_map FOREIGN KEY (seat_map_id) REFERENCES seat_maps (id) ON DELETE CASCADE
                )""");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS seats (
                    id                  BIGINT      NOT NULL AUTO_INCREMENT,
                    seat_row_id         BIGINT      NOT NULL,
                    ticket_category_id  BIGINT      NOT NULL,
                    column_index        INT         NOT NULL,
                    seat_number         INT         NOT NULL,
                    status              VARCHAR(10) NOT NULL DEFAULT 'AVAILABLE',
                    held_by             BIGINT      NULL,
                    held_until          DATETIME    NULL,
                    registration_id     BIGINT      NULL,
                    PRIMARY KEY (id),
                    UNIQUE KEY uk_seats_place (seat_row_id, column_index),
                    KEY idx_seats_status (status, held_until),
                    CONSTRAINT fk_seats_row          FOREIGN KEY (seat_row_id)        REFERENCES seat_rows (id)         ON DELETE CASCADE,
                    CONSTRAINT fk_seats_section      FOREIGN KEY (ticket_category_id) REFERENCES ticket_categories (id) ON DELETE CASCADE,
                    CONSTRAINT fk_seats_held_by      FOREIGN KEY (held_by)            REFERENCES users (id)             ON DELETE SET NULL,
                    CONSTRAINT fk_seats_registration FOREIGN KEY (registration_id)    REFERENCES registrations (id)     ON DELETE SET NULL,
                    CONSTRAINT chk_seats_status CHECK (status IN ('AVAILABLE', 'HELD', 'BOOKED'))
                )""");
    }

    /**
     * The first test version had "seats.event_id" and "seat_maps.seats_per_row" and was never used
     * for real bookings. If a local database still has it, remove it so the new tables can be made.
     */
    private void dropFirstTestVersion() {
        Integer old = jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'seat_maps' AND column_name = 'seats_per_row'""",
                Integer.class);
        if (old != null && old > 0) {
            jdbc.execute("DROP TABLE IF EXISTS seats");
            jdbc.execute("DROP TABLE IF EXISTS seat_maps");
        }
    }
}
