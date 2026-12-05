package com.eventsapp.history.service;

import com.eventsapp.history.dto.HistoryPageResponse;
import com.eventsapp.history.dto.UserHistoryResponse;
import com.eventsapp.history.model.UserHistory;
import com.eventsapp.history.repository.UserHistoryRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Saves history rows and reads them back (a user sees his own, the admin sees everybody's). */
@Service
public class UserHistoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserHistoryRepository history;
    private final UserRepository users;
    private final UserService userService;

    public UserHistoryService(UserHistoryRepository history, UserRepository users, UserService userService) {
        this.history = history;
        this.users = users;
        this.userService = userService;
    }

    /** Called by the filter after a request is done. */
    public void record(Long userId, Role role, String action, String description, String httpMethod,
                       String endpoint, int statusCode, String ipAddress, String userAgent) {
        history.save(new UserHistory(userId, role, action, description, httpMethod, endpoint,
                statusCode, ipAddress, userAgent));
    }

    /** History of one user (the user must exist). */
    @Transactional(readOnly = true)
    public HistoryPageResponse getOwnHistory(Long userId, String action, int page, int size) {
        userService.get(userId);
        return query(userId, action, page, size);
    }

    /** Admin only. userId = null means "everybody". */
    @Transactional(readOnly = true)
    public HistoryPageResponse getForAdmin(Long adminId, Long userId, String action, int page, int size) {
        userService.requireRole(adminId, Role.ADMIN);
        if (userId != null) {
            userService.get(userId);
        }
        return query(userId, action, page, size);
    }

    private HistoryPageResponse query(Long userId, String action, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));

        String cleanAction = (action == null || action.isBlank()) ? null : action.trim().toUpperCase();

        Page<UserHistory> result;
        if (userId != null && cleanAction != null) {
            result = history.findByUserIdAndAction(userId, cleanAction, pageable);
        } else if (userId != null) {
            result = history.findByUserId(userId, pageable);
        } else if (cleanAction != null) {
            result = history.findByAction(cleanAction, pageable);
        } else {
            result = history.findAll(pageable);
        }

        Set<Long> ids = new HashSet<>();
        result.forEach(h -> ids.add(h.getUserId()));
        Map<Long, String> names = new HashMap<>();
        for (User u : users.findAllById(ids)) {
            names.put(u.getId(), u.getFullName());
        }

        return new HistoryPageResponse(
                result.map(h -> UserHistoryResponse.from(h, names.get(h.getUserId()))).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
