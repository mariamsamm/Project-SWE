package com.eventsapp.user.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "admins": extra details of a user whose role is ADMIN. user_id is the key and the link to users. */
@Entity
@Table(name = "admins")
public class Admin {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "job_title", nullable = false, length = 100)
    private String jobTitle;

    public Admin() {
    }

    public Long getUserId() { return userId; }
    public String getJobTitle() { return jobTitle; }
}
