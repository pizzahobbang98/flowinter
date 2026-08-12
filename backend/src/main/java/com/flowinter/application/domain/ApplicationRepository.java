package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    boolean existsByCandidateIdAndCurrentStageIn(
            UUID candidateId,
            Collection<ApplicationStage> activeStages
    );
}
