package com.eventsapp.profile.controller;

import com.eventsapp.profile.dto.ProfileSettingsRequest;
import com.eventsapp.profile.dto.PublicProfileResponse;
import com.eventsapp.profile.service.SocialActionsService;
import com.eventsapp.profile.service.SocialProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * The Twitter-style profile.
 *   GET    /api/public/users/{id}?viewerId=           the profile (private ones are hidden from others)
 *   PUT    /api/users/{id}/social                      bio, favourite categories, private switch
 *   POST   /api/users/{id}/avatar | /banner            upload a picture (form field "file")
 *   DELETE /api/users/{id}/avatar | /banner            remove it
 *   GET/POST/DELETE /api/users/{id}/interests[/{eventId}]       "Interested" events
 *   GET/POST/DELETE /api/users/{id}/follows[/{organizerId}]     followed organizers
 *   GET    /api/public/organizers/{id}/followers                follower count
 */
@RestController
@RequestMapping("/api")
public class SocialProfileController {

    private final SocialProfileService profiles;
    private final SocialActionsService actions;

    public SocialProfileController(SocialProfileService profiles, SocialActionsService actions) {
        this.profiles = profiles;
        this.actions = actions;
    }

    @GetMapping("/public/users/{userId}")
    public PublicProfileResponse profile(@PathVariable Long userId, @RequestParam(required = false) Long viewerId) {
        return profiles.get(userId, viewerId);
    }

    @PutMapping("/users/{userId}/social")
    public PublicProfileResponse update(@PathVariable Long userId, @Valid @RequestBody ProfileSettingsRequest request) {
        return profiles.update(userId, request);
    }

    @PostMapping("/users/{userId}/{kind:avatar|banner}")
    public Map<String, String> upload(@PathVariable Long userId, @PathVariable String kind,
                                      @RequestParam("file") MultipartFile file) {
        return Map.of("path", profiles.savePicture(userId, kind, file));
    }

    @DeleteMapping("/users/{userId}/{kind:avatar|banner}")
    public Map<String, Boolean> remove(@PathVariable Long userId, @PathVariable String kind) {
        profiles.removePicture(userId, kind);
        return Map.of("removed", true);
    }

    @GetMapping("/users/{userId}/interests")
    public List<Long> interests(@PathVariable Long userId) {
        return actions.interests(userId);
    }

    @PostMapping("/users/{userId}/interests/{eventId}")
    public List<Long> addInterest(@PathVariable Long userId, @PathVariable Long eventId) {
        return actions.addInterest(userId, eventId);
    }

    @DeleteMapping("/users/{userId}/interests/{eventId}")
    public List<Long> removeInterest(@PathVariable Long userId, @PathVariable Long eventId) {
        return actions.removeInterest(userId, eventId);
    }

    @GetMapping("/users/{userId}/follows")
    public List<Long> follows(@PathVariable Long userId) {
        return actions.follows(userId);
    }

    @PostMapping("/users/{userId}/follows/{organizerId}")
    public List<Long> follow(@PathVariable Long userId, @PathVariable Long organizerId) {
        return actions.follow(userId, organizerId);
    }

    @DeleteMapping("/users/{userId}/follows/{organizerId}")
    public List<Long> unfollow(@PathVariable Long userId, @PathVariable Long organizerId) {
        return actions.unfollow(userId, organizerId);
    }

    @GetMapping("/public/organizers/{organizerId}/followers")
    public Map<String, Integer> followers(@PathVariable Long organizerId) {
        return Map.of("followers", actions.followerCount(organizerId));
    }
}
