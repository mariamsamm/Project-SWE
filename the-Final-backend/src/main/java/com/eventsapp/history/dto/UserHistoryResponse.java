package com.eventsapp.history.dto;

import com.eventsapp.history.model.UserHistory;
import com.eventsapp.user.model.Role;

import java.time.LocalDateTime;

/** One line of the history. userName is only useful in the admin view. */
public record UserHistoryResponse(
        Long id,
        Long userId,
        String userName,
        Role role,
        String action,
        String description,
        String httpMethod,
        String endpoint,
        int statusCode,
        boolean success,
        String ipAddress,
        LocalDateTime createdAt) {

    public static UserHistoryResponse from(UserHistory h, String userName) {
        return new UserHistoryResponse(h.getId(), h.getUserId(), userName, h.getRole(), h.getAction(),
                h.getDescription(), h.getHttpMethod(), h.getEndpoint(), h.getStatusCode(), h.isSuccess(),
                h.getIpAddress(), h.getCreatedAt());
    }
}
