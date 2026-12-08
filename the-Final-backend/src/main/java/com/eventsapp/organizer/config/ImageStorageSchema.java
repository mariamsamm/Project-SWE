package com.eventsapp.organizer.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates the stored_images table on an older database when the backend starts,
 * so nobody has to run SQL by hand on Railway. Uploaded pictures are saved there
 * (not on disk) because Railway wipes the disk on every redeploy.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ImageStorageSchema implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageSchema.class);

    private final JdbcTemplate jdbc;

    public ImageStorageSchema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS stored_images (
                        file_name     VARCHAR(64)  NOT NULL,
                        content_type  VARCHAR(40)  NOT NULL,
                        data          LONGBLOB     NOT NULL,
                        created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (file_name)
                    )
                    """);
        } catch (Exception ex) {
            log.error("Could not create stored_images. Picture uploads will fail until it exists. {}", ex.getMessage());
        }
    }
}
