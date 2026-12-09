package com.eventsapp.usher.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Adds what the ushers dashboard needs to an older database when the backend starts,
 * so nobody has to run SQL by hand on the hosted database (Railway):
 *
 *   users.role         allows 'USHER' (the CHECK rule of an old database only allows 3 roles)
 *   event_ushers       which usher works at which event
 *
 * It only adds what is missing and never deletes data. A fresh database made from
 * database/eventhub_database.sql already has both, so then this does nothing.
 */
@Component
public class UsherSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UsherSchema.class);

    private final JdbcTemplate jdbc;

    public UsherSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer usherAllowed = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.CHECK_CONSTRAINTS
                    WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'chk_users_role'
                      AND CHECK_CLAUSE LIKE '%USHER%'
                    """, Integer.class);
            if (usherAllowed == null || usherAllowed == 0) {
                Integer oldRule = jdbc.queryForObject("""
                        SELECT COUNT(*) FROM information_schema.CHECK_CONSTRAINTS
                        WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'chk_users_role'
                        """, Integer.class);
                if (oldRule != null && oldRule > 0) {
                    jdbc.execute("ALTER TABLE users DROP CHECK chk_users_role");
                }
                jdbc.execute("ALTER TABLE users ADD CONSTRAINT chk_users_role "
                        + "CHECK (role IN ('PARTICIPANT', 'ORGANIZER', 'ADMIN', 'USHER'))");
                log.info("The users table now allows the USHER role.");
            }

            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS event_ushers (
                        id           BIGINT    NOT NULL AUTO_INCREMENT,
                        event_id     BIGINT    NOT NULL,
                        usher_id     BIGINT    NOT NULL,
                        assigned_by  BIGINT,
                        assigned_at  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (id),
                        UNIQUE KEY uk_event_ushers (event_id, usher_id),
                        KEY idx_event_ushers_usher (usher_id),
                        CONSTRAINT fk_event_ushers_event       FOREIGN KEY (event_id)    REFERENCES events (id) ON DELETE CASCADE,
                        CONSTRAINT fk_event_ushers_usher       FOREIGN KEY (usher_id)    REFERENCES users (id)  ON DELETE CASCADE,
                        CONSTRAINT fk_event_ushers_assigned_by FOREIGN KEY (assigned_by) REFERENCES users (id)  ON DELETE SET NULL
                    )""");
        } catch (Exception ex) {
            log.error("Could not prepare the ushers tables. The ushers dashboard will fail until they exist. {}",
                    ex.getMessage());
        }
    }
}
