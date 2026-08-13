package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewerProfileRepository extends JpaRepository<InterviewerProfile, UUID> {

    Optional<InterviewerProfile> findByEmail(String email);

    List<InterviewerProfile> findByDepartmentNameAndInterviewerEligibleTrueOrderByNameAscIdAsc(
            String departmentName
    );
}
