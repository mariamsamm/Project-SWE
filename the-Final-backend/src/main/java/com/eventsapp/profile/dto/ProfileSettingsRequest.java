package com.eventsapp.profile.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PUT /api/users/{id}/social — the fun part of the profile (name and phone stay in /profile).
 *   bio                 up to 160 characters, like a tweet
 *   favoriteCategories  up to 5 category names (Music, Technology...)
 *   isPrivate           true = others only see the name, picture and banner
 */
public record ProfileSettingsRequest(
        @Size(max = 160, message = "The bio can be at most 160 characters.") String bio,
        @Size(max = 5, message = "Pick at most 5 favourite categories.") List<String> favoriteCategories,
        Boolean isPrivate) {
}
