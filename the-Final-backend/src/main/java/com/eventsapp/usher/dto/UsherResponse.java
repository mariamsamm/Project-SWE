package com.eventsapp.usher.dto;

import com.eventsapp.user.model.User;

import java.util.List;

/** An usher and the ids of the events they work at. */
public record UsherResponse(Long id, String fullName, String email, String phone, boolean active,
                            List<Long> eventIds) {

    public static UsherResponse from(User user, List<Long> eventIds) {
        return new UsherResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.isActive(), eventIds);
    }
}
