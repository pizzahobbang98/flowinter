package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    boolean existsByCandidateIdAndCurrentStageIn(
            UUID candidateId,
            Collection<ApplicationStage> activeStages
    );

    @EntityGraph(attributePaths = {"candidate", "job"})
    List<Application> findByCurrentStageInOrderByCreatedAtAscIdAsc(
            Collection<ApplicationStage> currentStages
    );

    Optional<Application> findByCandidateIdAndJobId(UUID candidateId, UUID jobId);

    @EntityGraph(attributePaths = {"candidate", "job"})
    Optional<Application> findByApplicationCode(String applicationCode);
}
