package com.eventsapp.notification.service;

import com.eventsapp.notification.dto.NotificationResponse;
import com.eventsapp.notification.model.Notification;
import com.eventsapp.notification.repository.NotificationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** In-app notifications for approvals, rejections, change requests and registrations. */
@Service
public class NotificationService {

    /** notifications.message is VARCHAR(500). */
    private static final int MAX_LENGTH = 500;

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final UserService userService;

    public NotificationService(NotificationRepository notifications, UserRepository users, UserService userService) {
        this.notifications = notifications;
        this.users = users;
        this.userService = userService;
    }

    /** Used by the other services. Joins the caller's transaction. Long messages are shortened to fit the column. */
    @Transactional
    public void send(Long userId, String message) {
        String text = message.length() > MAX_LENGTH ? message.substring(0, MAX_LENGTH - 3) + "..." : message;
        notifications.save(new Notification(userId, text));
    }

    @Transactional
    public void sendToAllAdmins(String message) {
        for (User admin : users.findByRole(Role.ADMIN)) {
            send(admin.getId(), message);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getFor(Long userId) {
        userService.get(userId);
        return notifications.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        userService.get(userId);
        return notifications.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAllRead(Long userId) {
        userService.get(userId);
        List<Notification> list = notifications.findByUserIdOrderByCreatedAtDescIdDesc(userId);
        for (Notification n : list) {
            n.markRead();
        }
        notifications.saveAll(list);
    }
}
