package com.eventsapp.feedback.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates the feedback table when the backend starts, if it is missing.
 * The Railway database was made before feedback existed, so every feedback page (and the profile,
 * which counts reviews) failed with error 500 there. Same table as in database/eventhub_database.sql.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FeedbackSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FeedbackSchema.class);

    private final JdbcTemplate jdbc;

    public FeedbackSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS feedback (
                        feedback_id          BIGINT        NOT NULL AUTO_INCREMENT,
                        user_id              BIGINT        NOT NULL,
                        event_id             BIGINT,
                        event_rating         TINYINT,
                        organizer_rating     TINYINT,
                        event_comment        VARCHAR(1000),
                        organizer_comment    VARCHAR(1000),
                        website_rating       TINYINT,
                        booking_ease_rating  TINYINT,
                        navigation_rating    TINYINT,
                        website_comment      VARCHAR(1000),
                        created_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (feedback_id),
                        UNIQUE KEY uk_feedback_user_event (user_id, event_id),
                        KEY idx_feedback_event (event_id),
                        CONSTRAINT fk_feedback_user  FOREIGN KEY (user_id)  REFERENCES users (id)  ON DELETE CASCADE,
                        CONSTRAINT fk_feedback_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
                        CONSTRAINT chk_feedback_event_rating      CHECK (event_rating        BETWEEN 1 AND 5),
                        CONSTRAINT chk_feedback_organizer_rating  CHECK (organizer_rating    BETWEEN 1 AND 5),
                        CONSTRAINT chk_feedback_website_rating    CHECK (website_rating      BETWEEN 1 AND 5),
                        CONSTRAINT chk_feedback_booking_rating    CHECK (booking_ease_rating BETWEEN 1 AND 5),
                        CONSTRAINT chk_feedback_navigation_rating CHECK (navigation_rating   BETWEEN 1 AND 5),
                        CONSTRAINT chk_feedback_event_part CHECK (
                            (event_rating IS NULL AND organizer_rating IS NULL)
                            OR (event_rating IS NOT NULL AND organizer_rating IS NOT NULL)),
                        CONSTRAINT chk_feedback_website_part CHECK (
                            (website_rating IS NULL AND booking_ease_rating IS NULL AND navigation_rating IS NULL)
                            OR (website_rating IS NOT NULL AND booking_ease_rating IS NOT NULL
                                AND navigation_rating IS NOT NULL)),
                        CONSTRAINT chk_feedback_not_empty CHECK (event_rating IS NOT NULL OR website_rating IS NOT NULL)
                    )
                    """);
        } catch (Exception ex) {
            log.error("Could not create the feedback table. Feedback pages will fail until it exists. {}",
                    ex.getMessage());
        }
    }
}
