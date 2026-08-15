package com.flowinter.application.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "interviewer_profiles",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_interviewer_profiles_email",
                columnNames = "email"
        ),
        indexes = @Index(
                name = "idx_interviewer_profiles_department_eligible",
                columnList = "department_name,interviewer_eligible"
        )
)
public class InterviewerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(name = "department_name", nullable = false)
    private String departmentName;

    @Column(name = "role_title", nullable = false)
    private String roleTitle;

    @Column(name = "interviewer_eligible", nullable = false)
    private boolean interviewerEligible;

    @Column(name = "google_calendar_id", unique = true)
    private String googleCalendarId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InterviewerProfile() {
    }

    public InterviewerProfile(
            String name,
            String email,
            String departmentName,
            String roleTitle,
            boolean interviewerEligible
    ) {
        this.name = name;
        this.email = email;
        this.departmentName = departmentName;
        this.roleTitle = roleTitle;
        this.interviewerEligible = interviewerEligible;
    }

    @PrePersist
    void setCreatedAndUpdatedAt() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void setUpdatedAt() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public boolean isInterviewerEligible() {
        return interviewerEligible;
    }

    public String getGoogleCalendarId() {
        return googleCalendarId;
    }

    public void configureGoogleCalendar(String googleCalendarId) {
        this.googleCalendarId = googleCalendarId;
    }
}
