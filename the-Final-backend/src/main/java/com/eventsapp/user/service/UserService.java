package com.eventsapp.user.service;

import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Finds users and checks that a user has the role needed for an action (used by every other package). */
@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public User get(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found."));
    }

    /** The user must exist, be active and have this role. */
    @Transactional(readOnly = true)
    public User requireRole(Long userId, Role role) {
        User user = get(userId);
        if (user.getRole() != role) {
            throw new ForbiddenException("This action is only for users with the role " + role + ".");
        }
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Contact the admin.");
        }
        return user;
    }
}
