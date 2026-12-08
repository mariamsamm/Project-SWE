package com.eventsapp.organizer.config;

import com.eventsapp.organizer.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gives some events a good photo when the backend starts, straight in the database.
 * Needed because published events can't be edited, and their old uploads were lost on a Railway redeploy.
 *
 * For each rule: events whose name matches get the photo from resources/event-photos, but only when
 * their current picture is missing (no picture, or an upload that no longer exists), or when it is
 * exactly `replacePath` (e.g. the hackathon used the workshop's picture). Pictures that work are never touched.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE) // after ImageStorageSchema has created stored_images
public class EventPhotoFixer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EventPhotoFixer.class);

    /** namePattern is a SQL LIKE on the lower-case event name. */
    private record Rule(String namePattern, String photo, String replacePath) {}

    private static final List<Rule> RULES = List.of(
            new Rule("%saint levant%", "saint-levant.jpg", null),
            new Rule("%cairokee%", "cairokee.jpg", null),
            new Rule("%shakira%", "shakira.jpg", null),
            new Rule("%hackathon%", "hackathon.jpg", "/images/workshop.jpg"));

    private final JdbcTemplate jdbc;
    private final FileStorageService storage;

    public EventPhotoFixer(JdbcTemplate jdbc, FileStorageService storage) {
        this.jdbc = jdbc;
        this.storage = storage;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Rule rule : RULES) {
            try {
                fix(rule);
            } catch (Exception ex) {
                log.error("Could not set the photo {}: {}", rule.photo(), ex.getMessage());
            }
        }
    }

    private void fix(Rule rule) throws IOException {
        List<Map<String, Object>> events = jdbc.queryForList(
                "SELECT id, image_path FROM events WHERE LOWER(name) LIKE ?", rule.namePattern());
        for (Map<String, Object> event : events) {
            String current = (String) event.get("image_path");
            if (!needsPhoto(current, rule)) {
                continue;
            }
            String path = savePhoto(rule.photo());
            jdbc.update("UPDATE events SET image_path = ? WHERE id = ?", path, event.get("id"));
            log.info("Event {} now uses the photo {}", event.get("id"), rule.photo());
        }
    }

    private boolean needsPhoto(String current, Rule rule) {
        if (current == null || current.isBlank()) return true;
        if (current.equals(rule.replacePath())) return true;
        if (current.startsWith("/uploads/")) {
            return storage.find(current.substring("/uploads/".length())).isEmpty();
        }
        return false;
    }

    /** Saves the photo once in stored_images under a fixed name, and returns its /uploads/ path. */
    private String savePhoto(String photo) throws IOException {
        String fileName = UUID.nameUUIDFromBytes(("event-photo:" + photo).getBytes(StandardCharsets.UTF_8)) + ".jpg";
        Integer saved = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stored_images WHERE file_name = ?", Integer.class, fileName);
        if (saved == null || saved == 0) {
            try (InputStream in = new ClassPathResource("event-photos/" + photo).getInputStream()) {
                jdbc.update("INSERT INTO stored_images (file_name, content_type, data) VALUES (?, ?, ?)",
                        fileName, "image/jpeg", in.readAllBytes());
            }
        }
        return "/uploads/" + fileName;
    }
}
