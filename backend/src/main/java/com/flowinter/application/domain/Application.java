package com.flowinter.application.domain;

import com.flowinter.candidate.domain.Candidate;
import com.flowinter.job.domain.Job;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "applications",
        indexes = {
                @Index(name = "idx_applications_candidate_stage", columnList = "candidate_id,current_stage"),
                @Index(name = "idx_applications_job_stage", columnList = "job_id,current_stage"),
                @Index(name = "idx_applications_current_stage", columnList = "current_stage")
        }
)
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "application_code", nullable = false, unique = true)
    private String applicationCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false)
    private ApplicationStage currentStage;

    @Column(name = "current_stage_entered_at", nullable = false)
    private Instant currentStageEnteredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Application() {
    }

    public Application(
            Candidate candidate,
            Job job,
            String applicationCode
    ) {
        this(candidate, job, applicationCode, ApplicationStage.DOCUMENT_REVIEW, Instant.now());
    }

    public Application(
            Candidate candidate,
            Job job,
            String applicationCode,
            ApplicationStage currentStage,
            Instant currentStageEnteredAt
    ) {
        this.candidate = candidate;
        this.job = job;
        this.applicationCode = applicationCode;
        this.currentStage = currentStage;
        this.currentStageEnteredAt = currentStageEnteredAt;
    }

    public void changeStage(ApplicationStage targetStage, Instant enteredAt) {
        this.currentStage = targetStage;
        this.currentStageEnteredAt = enteredAt;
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

    public Candidate getCandidate() {
        return candidate;
    }

    public Job getJob() {
        return job;
    }

    public String getApplicationCode() {
        return applicationCode;
    }

    public ApplicationStage getCurrentStage() {
        return currentStage;
    }

    public Instant getCurrentStageEnteredAt() {
        return currentStageEnteredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
