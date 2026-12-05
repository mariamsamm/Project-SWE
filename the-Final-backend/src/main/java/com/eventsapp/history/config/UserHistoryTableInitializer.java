package com.eventsapp.history.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate does not create tables here (ddl-auto=none), so this makes the "user_history" table on startup
 * if it is missing. It is the same table as database/user_history.sql. Nothing else is touched.
 */
@Component
public class UserHistoryTableInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UserHistoryTableInitializer.class);

    private final JdbcTemplate jdbc;

    public UserHistoryTableInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS user_history (
                        id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        user_id     BIGINT       NOT NULL,
                        role        VARCHAR(20)  NOT NULL,
                        action      VARCHAR(50)  NOT NULL,
                        description VARCHAR(500) NOT NULL,
                        http_method VARCHAR(10)  NOT NULL,
                        endpoint    VARCHAR(255) NOT NULL,
                        status_code INT          NOT NULL,
                        is_success  BOOLEAN      NOT NULL,
                        ip_address  VARCHAR(64),
                        user_agent  VARCHAR(255),
                        created_at  DATETIME     NOT NULL,
                        INDEX idx_user_history_user_time (user_id, created_at),
                        INDEX idx_user_history_action (action)
                    ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4
                    """);
        } catch (Exception ex) {
            log.warn("Could not create the user_history table. Run database/user_history.sql by hand. {}", ex.getMessage());
        }
    }
}
