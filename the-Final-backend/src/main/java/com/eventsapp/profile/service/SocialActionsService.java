package com.eventsapp.profile.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * "Interested ⭐" on events and "Follow" on organizers.
 * Followers get a notification when an organizer's new event is published.
 */
@Service
public class SocialActionsService {

    private static final Logger log = LoggerFactory.getLogger(SocialActionsService.class);

    private final JdbcTemplate jdbc;
    private final UserService users;
    private final NotificationService notifications;

    public SocialActionsService(JdbcTemplate jdbc, UserService users, NotificationService notifications) {
        this.jdbc = jdbc;
        this.users = users;
        this.notifications = notifications;
    }

    // ---------- Interested ----------

    public List<Long> interests(Long userId) {
        users.get(userId);
        return jdbc.queryForList("SELECT event_id FROM event_interests WHERE user_id = ?", Long.class, userId);
    }

    public List<Long> addInterest(Long userId, Long eventId) {
        users.get(userId);
        Integer published = jdbc.queryForObject(
                "SELECT COUNT(*) FROM events WHERE id = ? AND status = 'PUBLISHED'", Integer.class, eventId);
        if (published == null || published == 0) {
            throw new ResourceNotFoundException("Event " + eventId + " was not found.");
        }
        jdbc.update("INSERT IGNORE INTO event_interests (user_id, event_id) VALUES (?, ?)", userId, eventId);
        return interests(userId);
    }

    public List<Long> removeInterest(Long userId, Long eventId) {
        jdbc.update("DELETE FROM event_interests WHERE user_id = ? AND event_id = ?", userId, eventId);
        return interests(userId);
    }

    // ---------- Follow ----------

    public List<Long> follows(Long userId) {
        users.get(userId);
        return jdbc.queryForList("SELECT organizer_id FROM organizer_follows WHERE user_id = ?", Long.class, userId);
    }

    public List<Long> follow(Long userId, Long organizerId) {
        users.get(userId);
        if (userId.equals(organizerId)) {
            throw new BadRequestException("You can't follow yourself.");
        }
        Integer organizer = jdbc.queryForObject(
                "SELECT COUNT(*) FROM organizers WHERE user_id = ?", Integer.class, organizerId);
        if (organizer == null || organizer == 0) {
            throw new ResourceNotFoundException("Organizer " + organizerId + " was not found.");
        }
        jdbc.update("INSERT IGNORE INTO organizer_follows (user_id, organizer_id) VALUES (?, ?)", userId, organizerId);
        return follows(userId);
    }

    public List<Long> unfollow(Long userId, Long organizerId) {
        jdbc.update("DELETE FROM organizer_follows WHERE user_id = ? AND organizer_id = ?", userId, organizerId);
        return follows(userId);
    }

    /** How many people follow this organizer (shown on their events). */
    public int followerCount(Long organizerId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM organizer_follows WHERE organizer_id = ?", Integer.class, organizerId);
        return n == null ? 0 : n;
    }

    /**
     * Tells every follower that the organizer has a new event. Called when the admin publishes it.
     * A failure here must never stop the event from being published, so it is only logged.
     */
    public void notifyFollowers(Long organizerId, String eventName) {
        try {
            String organizer = jdbc.query("""
                    SELECT COALESCE(o.organization_name, u.full_name) FROM organizers o
                    JOIN users u ON u.id = o.user_id WHERE o.user_id = ?""",
                    rs -> rs.next() ? rs.getString(1) : "An organizer you follow", organizerId);
            List<Long> followers = jdbc.queryForList(
                    "SELECT user_id FROM organizer_follows WHERE organizer_id = ?", Long.class, organizerId);
            for (Long follower : followers) {
                notifications.send(follower, "New event from " + organizer + ": \"" + eventName
                        + "\" is now open for booking.");
            }
        } catch (Exception ex) {
            log.error("Could not notify the followers of organizer {}: {}", organizerId, ex.getMessage());
        }
    }
}
