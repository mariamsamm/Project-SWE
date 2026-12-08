package com.eventsapp.profile.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Creates the tables of the social profile when the backend starts, so an older database
 * (like the one on Railway) gets them without running SQL by hand:
 *   user_profiles      bio, profile picture, banner, favourite categories, private switch
 *   event_interests    events a user marked "Interested"
 *   organizer_follows  organizers a user follows
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SocialProfileSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SocialProfileSchema.class);

    private static final List<String> TABLES = List.of(
            """
            CREATE TABLE IF NOT EXISTS user_profiles (
                user_id              BIGINT        NOT NULL,
                bio                  VARCHAR(160)  NULL,
                avatar_path          VARCHAR(255)  NULL,
                banner_path          VARCHAR(255)  NULL,
                favorite_categories  VARCHAR(255)  NULL,
                is_private           BOOLEAN       NOT NULL DEFAULT FALSE,
                PRIMARY KEY (user_id),
                CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS event_interests (
                user_id     BIGINT    NOT NULL,
                event_id    BIGINT    NOT NULL,
                created_at  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (user_id, event_id),
                CONSTRAINT fk_interest_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                CONSTRAINT fk_interest_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS organizer_follows (
                user_id       BIGINT    NOT NULL,
                organizer_id  BIGINT    NOT NULL,
                created_at    DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (user_id, organizer_id),
                CONSTRAINT fk_follow_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                CONSTRAINT fk_follow_organizer FOREIGN KEY (organizer_id) REFERENCES organizers (user_id) ON DELETE CASCADE
            )
            """);

    private final JdbcTemplate jdbc;

    public SocialProfileSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String sql : TABLES) {
            try {
                jdbc.execute(sql);
            } catch (Exception ex) {
                log.error("Could not create a social profile table: {}", ex.getMessage());
            }
        }
    }
}
