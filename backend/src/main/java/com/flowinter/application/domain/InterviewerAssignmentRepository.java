package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InterviewerAssignmentRepository extends JpaRepository<InterviewerAssignment, UUID> {

    boolean existsByApplicationId(UUID applicationId);

    boolean existsByApplicationIdAndInterviewerReference(
            UUID applicationId,
            String interviewerReference
    );
}
