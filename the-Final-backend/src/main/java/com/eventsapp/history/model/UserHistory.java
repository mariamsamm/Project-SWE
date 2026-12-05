package com.eventsapp.history.model;

import com.eventsapp.user.model.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Table "user_history": one row for every action a user did on the website. */
@Entity
@Table(name = "user_history")
public class UserHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    /** Short code such as LOGIN, REGISTERED_FOR_EVENT, EVENT_CREATED. */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "endpoint", nullable = false, length = 255)
    private String endpoint;

    @Column(name = "status_code", nullable = false)
    private int statusCode;

    @Column(name = "is_success", nullable = false)
    private boolean success;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public UserHistory() {
    }

    public UserHistory(Long userId, Role role, String action, String description, String httpMethod,
                       String endpoint, int statusCode, String ipAddress, String userAgent) {
        this.userId = userId;
        this.role = role;
        this.action = action;
        this.description = cut(description, 500);
        this.httpMethod = httpMethod;
        this.endpoint = cut(endpoint, 255);
        this.statusCode = statusCode;
        this.success = statusCode < 400;
        this.ipAddress = cut(ipAddress, 64);
        this.userAgent = cut(userAgent, 255);
        this.createdAt = LocalDateTime.now();
    }

    private static String cut(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : text.substring(0, max);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Role getRole() { return role; }
    public String getAction() { return action; }
    public String getDescription() { return description; }
    public String getHttpMethod() { return httpMethod; }
    public String getEndpoint() { return endpoint; }
    public int getStatusCode() { return statusCode; }
    public boolean isSuccess() { return success; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
