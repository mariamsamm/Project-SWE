package com.eventsapp.user.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Table "organizers": extra details of a user whose role is ORGANIZER. An admin approves a person first. */
@Entity
@Table(name = "organizers")
public class Organizer {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "organization_name", nullable = false, length = 150)
    private String organizationName;

    @Column(name = "department", length = 100)
    private String department;

    @Column(name = "bio", length = 500)
    private String bio;

    /** The id of the admin who approved this organizer. */
    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    public Organizer() {
    }

    public Organizer(Long userId, String organizationName, String department, String bio, Long approvedBy) {
        this.userId = userId;
        this.organizationName = organizationName;
        this.department = department;
        this.bio = bio;
        this.approvedBy = approvedBy;
        this.approvedAt = LocalDateTime.now();
    }

    public Long getUserId() { return userId; }
    public String getOrganizationName() { return organizationName; }
    public String getDepartment() { return department; }
    public String getBio() { return bio; }
    public Long getApprovedBy() { return approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
}
