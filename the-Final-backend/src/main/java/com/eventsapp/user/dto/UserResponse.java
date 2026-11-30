package com.eventsapp.user.dto;

import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;

import java.time.LocalDate;

/** The password hash is never sent. organizationName is only filled for organizers. */
public record UserResponse(Long id, String fullName, String email, Role role, String phone,
                           LocalDate dateOfBirth, boolean active, String organizationName) {

    public static UserResponse from(User user) {
        return from(user, null);
    }

    public static UserResponse from(User user, String organizationName) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getPhone(), user.getDateOfBirth(), user.isActive(), organizationName);
    }
}
