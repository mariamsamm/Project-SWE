package com.eventsapp.user.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Table "email_verifications": the pending code of a user. Only the BCrypt hash of the code is stored. */
@Entity
@Table(name = "email_verifications")
public class EmailVerification {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "code_hash", nullable = false, length = 100)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "last_sent_at", nullable = false)
    private LocalDateTime lastSentAt;

    public EmailVerification() {
    }

    public EmailVerification(Long userId, String codeHash, LocalDateTime expiresAt, LocalDateTime lastSentAt) {
        this.userId = userId;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.lastSentAt = lastSentAt;
        this.attempts = 0;
    }

    public void addAttempt() {
        attempts++;
    }

    public Long getUserId() { return userId; }
    public String getCodeHash() { return codeHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public int getAttempts() { return attempts; }
    public LocalDateTime getLastSentAt() { return lastSentAt; }
}
