package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;

public interface InterviewerAssignmentRepository extends JpaRepository<InterviewerAssignment, UUID> {

    boolean existsByApplicationId(UUID applicationId);

    boolean existsByApplicationIdAndInterviewerProfileId(
            UUID applicationId,
            UUID interviewerProfileId
    );

    List<InterviewerAssignment> findByApplicationIdOrderByCreatedAtAscIdAsc(UUID applicationId);
}
