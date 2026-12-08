package com.eventsapp.profile.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GET /api/public/users/{id}?viewerId= — a Twitter-style profile.
 * When the profile is private and the viewer is someone else, only the top part is filled
 * (name, pictures, role) and the lists are empty.
 * Upcoming tickets and ticket codes are never in here: only the owner sees them, on My tickets.
 */
public record PublicProfileResponse(
        Long id,
        String name,
        String role,
        String organizationName,
        String avatarPath,
        String bannerPath,
        String bio,
        List<String> favoriteCategories,
        boolean isPrivate,
        boolean hidden,
        LocalDateTime joinedAt,
        Stats stats,
        List<Badge> badges,
        List<EventStamp> attended,
        List<EventCard> interested,
        List<FollowedOrganizer> following) {

    /** The numbers under the name. */
    public record Stats(int attended, int upcoming, int reviews, int following) {}

    /** Every badge is listed; the ones not earned yet are shown locked. */
    public record Badge(String id, String label, String description, boolean earned) {}

    /** An event the user went to (ticket checked in), with the stars they gave it, if any. */
    public record EventStamp(Long eventId, String eventName, String imagePath, String category,
                             LocalDateTime date, Integer rating) {}

    /** A published event the user marked "Interested". */
    public record EventCard(Long eventId, String eventName, String imagePath, String category,
                            LocalDateTime date) {}

    /** An organizer the user follows. */
    public record FollowedOrganizer(Long organizerId, String name, String organizationName) {}
}
