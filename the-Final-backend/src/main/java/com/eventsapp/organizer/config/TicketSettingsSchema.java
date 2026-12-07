package com.eventsapp.organizer.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adds the newer ticket_categories columns to an older database when the backend starts
 * (only the ones that are missing), so nobody has to run SQL by hand on Railway:
 *   sort_order     the order the organizer chose (existing tickets keep their old order)
 *   description    short line under the ticket name
 *   sale_start / sale_end   optional sale dates (early bird)
 *   max_per_order  optional limit per booking
 *   paused         hidden from buyers without deleting it
 * All of them are optional for organizers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TicketSettingsSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TicketSettingsSchema.class);

    private static final Map<String, String> COLUMNS = new LinkedHashMap<>();
    static {
        COLUMNS.put("sort_order", "INT NOT NULL DEFAULT 0");
        COLUMNS.put("description", "VARCHAR(200) NULL");
        COLUMNS.put("sale_start", "DATETIME NULL");
        COLUMNS.put("sale_end", "DATETIME NULL");
        COLUMNS.put("max_per_order", "INT NULL");
        COLUMNS.put("paused", "BOOLEAN NOT NULL DEFAULT FALSE");
    }

    private final JdbcTemplate jdbc;

    public TicketSettingsSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        COLUMNS.forEach((column, type) -> {
            try {
                Integer found = jdbc.queryForObject("""
                        SELECT COUNT(*) FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ticket_categories' AND COLUMN_NAME = ?
                        """, Integer.class, column);
                if (found == null || found == 0) {
                    jdbc.execute("ALTER TABLE ticket_categories ADD COLUMN " + column + " " + type);
                    log.info("Added ticket_categories.{}", column);
                }
            } catch (Exception ex) {
                log.error("Could not add ticket_categories.{}. Loading events will fail until it exists. {}",
                        column, ex.getMessage());
            }
        });
    }
}
