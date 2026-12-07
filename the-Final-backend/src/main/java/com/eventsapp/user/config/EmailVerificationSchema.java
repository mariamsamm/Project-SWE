package com.eventsapp.user.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Adds what email verification needs to an older database when the backend starts,
 * so nobody has to run SQL by hand on the hosted database (Railway):
 *
 *   users.email_verified   TRUE for every account that already exists (demo accounts keep working)
 *   email_verifications    the pending 6-digit code of each new signup
 *
 * It only adds what is missing and never deletes data. A fresh database made from
 * database/eventhub_database.sql already has both, so then this does nothing.
 */
@Component
public class EmailVerificationSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationSchema.class);

    private final JdbcTemplate jdbc;

    public EmailVerificationSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer found = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'email_verified'
                    """, Integer.class);
            if (found == null || found == 0) {
                jdbc.execute("ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE AFTER is_active");
                log.info("Added users.email_verified (existing accounts are marked as verified).");
            }

            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS email_verifications (
                        user_id       BIGINT       NOT NULL,
                        code_hash     VARCHAR(100) NOT NULL,
                        expires_at    DATETIME     NOT NULL,
                        attempts      INT          NOT NULL DEFAULT 0,
                        last_sent_at  DATETIME     NOT NULL,
                        PRIMARY KEY (user_id),
                        CONSTRAINT fk_email_verifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
                    )""");
        } catch (Exception ex) {
            log.error("Could not prepare the email verification tables. Sign up and log in will fail until they exist. {}",
                    ex.getMessage());
        }
    }
}
