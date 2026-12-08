package com.eventsapp.profile.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.organizer.service.FileStorageService;
import com.eventsapp.profile.dto.ProfileSettingsRequest;
import com.eventsapp.profile.dto.PublicProfileResponse;
import com.eventsapp.profile.dto.PublicProfileResponse.Badge;
import com.eventsapp.profile.dto.PublicProfileResponse.EventCard;
import com.eventsapp.profile.dto.PublicProfileResponse.EventStamp;
import com.eventsapp.profile.dto.PublicProfileResponse.FollowedOrganizer;
import com.eventsapp.profile.dto.PublicProfileResponse.Stats;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The Twitter-style profile: pictures, bio, favourite categories, stats, badges and event "stamps".
 * The data lives in user_profiles (plus registrations, feedback, event_interests, organizer_follows).
 */
@Service
public class SocialProfileService {

    private final JdbcTemplate jdbc;
    private final UserService users;
    private final FileStorageService storage;

    public SocialProfileService(JdbcTemplate jdbc, UserService users, FileStorageService storage) {
        this.jdbc = jdbc;
        this.users = users;
        this.storage = storage;
    }

    // ---------- reading ----------

    /** The profile of `userId` as `viewerId` sees it (viewerId may be null for a visitor). */
    public PublicProfileResponse get(Long userId, Long viewerId) {
        User user = users.get(userId);
        Map<String, Object> extra = settings(userId);
        boolean isPrivate = Boolean.TRUE.equals(extra.get("is_private"));
        boolean hidden = isPrivate && !Objects.equals(userId, viewerId);
        String organization = jdbc.query(
                "SELECT organization_name FROM organizers WHERE user_id = ?",
                rs -> rs.next() ? rs.getString(1) : null, userId);

        if (hidden) {
            return new PublicProfileResponse(user.getId(), user.getFullName(), user.getRole().name(), organization,
                    (String) extra.get("avatar_path"), (String) extra.get("banner_path"), null, List.of(),
                    true, true, user.getCreatedAt(), new Stats(0, 0, 0, 0), List.of(), List.of(), List.of(), List.of());
        }

        List<EventStamp> attended = attended(userId);
        int upcoming = count("""
                SELECT COUNT(*) FROM registrations r JOIN events e ON e.id = r.event_id
                WHERE r.user_id = ? AND r.status = 'CONFIRMED' AND e.start_date_time > NOW()""", userId);
        int reviews = count("SELECT COUNT(*) FROM feedback WHERE user_id = ? AND event_id IS NOT NULL", userId);
        List<FollowedOrganizer> following = following(userId);

        return new PublicProfileResponse(user.getId(), user.getFullName(), user.getRole().name(), organization,
                (String) extra.get("avatar_path"), (String) extra.get("banner_path"), (String) extra.get("bio"),
                categories((String) extra.get("favorite_categories")), isPrivate, false, user.getCreatedAt(),
                new Stats(attended.size(), upcoming, reviews, following.size()),
                badges(userId, attended, reviews), attended, interested(userId), following);
    }

    private List<EventStamp> attended(Long userId) {
        return jdbc.query("""
                SELECT e.id, e.name, e.image_path, c.name AS category, e.start_date_time,
                       (SELECT f.event_rating FROM feedback f
                         WHERE f.user_id = r.user_id AND f.event_id = e.id LIMIT 1) AS rating
                FROM registrations r
                JOIN events e ON e.id = r.event_id
                LEFT JOIN categories c ON c.id = e.category_id
                WHERE r.user_id = ? AND r.status = 'CONFIRMED' AND r.checked_in_at IS NOT NULL
                GROUP BY e.id, e.name, e.image_path, c.name, e.start_date_time, r.user_id
                ORDER BY e.start_date_time DESC""",
                (rs, i) -> new EventStamp(rs.getLong("id"), rs.getString("name"), rs.getString("image_path"),
                        rs.getString("category"), toDateTime(rs.getTimestamp("start_date_time")),
                        (Integer) rs.getObject("rating", Integer.class)),
                userId);
    }

    private List<EventCard> interested(Long userId) {
        return jdbc.query("""
                SELECT e.id, e.name, e.image_path, c.name AS category, e.start_date_time
                FROM event_interests i
                JOIN events e ON e.id = i.event_id
                LEFT JOIN categories c ON c.id = e.category_id
                WHERE i.user_id = ? AND e.status = 'PUBLISHED'
                ORDER BY e.start_date_time""",
                (rs, i) -> new EventCard(rs.getLong("id"), rs.getString("name"), rs.getString("image_path"),
                        rs.getString("category"), toDateTime(rs.getTimestamp("start_date_time"))),
                userId);
    }

    private List<FollowedOrganizer> following(Long userId) {
        return jdbc.query("""
                SELECT o.user_id, u.full_name, o.organization_name
                FROM organizer_follows f
                JOIN organizers o ON o.user_id = f.organizer_id
                JOIN users u ON u.id = o.user_id
                WHERE f.user_id = ?
                ORDER BY f.created_at DESC""",
                (rs, i) -> new FollowedOrganizer(rs.getLong(1), rs.getString(2), rs.getString(3)),
                userId);
    }

    /** All badges, each marked earned or not. */
    private List<Badge> badges(Long userId, List<EventStamp> attended, int reviews) {
        long music = attended.stream().filter(e -> "Music".equalsIgnoreCase(e.category())).count();
        long kinds = attended.stream().map(EventStamp::category).filter(Objects::nonNull).distinct().count();
        boolean earlyBird = count("""
                SELECT COUNT(*) FROM registrations r
                JOIN registration_items ri ON ri.registration_id = r.id
                JOIN ticket_categories t ON t.id = ri.ticket_category_id
                WHERE r.user_id = ? AND r.status = 'CONFIRMED'
                  AND t.sale_end IS NOT NULL AND r.created_at <= t.sale_end""", userId) > 0;

        List<Badge> list = new ArrayList<>();
        list.add(new Badge("first-event", "First event", "Attend your first event", !attended.isEmpty()));
        list.add(new Badge("regular", "Regular", "Attend 5 events", attended.size() >= 5));
        list.add(new Badge("music-lover", "Music lover", "Attend 3 music events", music >= 3));
        list.add(new Badge("explorer", "Explorer", "Attend events in 3 different categories", kinds >= 3));
        list.add(new Badge("early-bird", "Early bird", "Book an early-bird ticket", earlyBird));
        list.add(new Badge("reviewer", "Reviewer", "Rate an event you attended", reviews > 0));
        return list;
    }

    // ---------- changing ----------

    /** Saves bio, favourite categories and the private switch. */
    public PublicProfileResponse update(Long userId, ProfileSettingsRequest request) {
        users.get(userId);
        String bio = request.bio() == null || request.bio().isBlank() ? null : request.bio().trim();
        if (bio != null && bio.length() > 160) {
            throw new BadRequestException("The bio can be at most 160 characters.");
        }
        List<String> chosen = request.favoriteCategories() == null ? List.of()
                : request.favoriteCategories().stream().filter(Objects::nonNull).map(String::trim)
                        .filter(s -> !s.isEmpty()).distinct().toList();
        if (chosen.size() > 5) {
            throw new BadRequestException("Pick at most 5 favourite categories.");
        }
        List<String> known = jdbc.queryForList("SELECT name FROM categories", String.class);
        for (String category : chosen) {
            if (known.stream().noneMatch(category::equalsIgnoreCase)) {
                throw new BadRequestException("Unknown category: " + category);
            }
        }
        jdbc.update("""
                INSERT INTO user_profiles (user_id, bio, favorite_categories, is_private) VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE bio = VALUES(bio), favorite_categories = VALUES(favorite_categories),
                                        is_private = VALUES(is_private)""",
                userId, bio, chosen.isEmpty() ? null : String.join(",", chosen),
                Boolean.TRUE.equals(request.isPrivate()));
        return get(userId, userId);
    }

    /** Saves a new profile picture ("avatar") or banner ("banner"); returns its path. */
    public String savePicture(Long userId, String kind, MultipartFile file) {
        users.get(userId);
        String column = switch (kind) {
            case "avatar" -> "avatar_path";
            case "banner" -> "banner_path";
            default -> throw new BadRequestException("Unknown picture type: " + kind);
        };
        String path = storage.store(file);
        jdbc.update("INSERT INTO user_profiles (user_id, " + column + ") VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE " + column + " = VALUES(" + column + ")", userId, path);
        return path;
    }

    /** Removes the profile picture or banner (back to initials / the default gradient). */
    public void removePicture(Long userId, String kind) {
        users.get(userId);
        String column = switch (kind) {
            case "avatar" -> "avatar_path";
            case "banner" -> "banner_path";
            default -> throw new BadRequestException("Unknown picture type: " + kind);
        };
        jdbc.update("UPDATE user_profiles SET " + column + " = NULL WHERE user_id = ?", userId);
    }

    // ---------- helpers ----------

    private Map<String, Object> settings(Long userId) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM user_profiles WHERE user_id = ?", userId);
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    private int count(String sql, Long userId) {
        Integer n = jdbc.queryForObject(sql, Integer.class, userId);
        return n == null ? 0 : n;
    }

    private static List<String> categories(String saved) {
        return saved == null || saved.isBlank() ? List.of() : Arrays.asList(saved.split(","));
    }

    private static LocalDateTime toDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
