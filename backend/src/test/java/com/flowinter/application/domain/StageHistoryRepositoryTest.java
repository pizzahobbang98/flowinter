package com.flowinter.application.domain;

import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.Job;
import com.flowinter.job.domain.JobRepository;
import com.flowinter.job.domain.JobStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class StageHistoryRepositoryTest {

    @Autowired
    private StageHistoryRepository stageHistoryRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsCurrentStageHistory() {
        Job savedJob = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", "BE-002", JobStatus.OPEN)
        );
        Candidate savedCandidate = candidateRepository.saveAndFlush(
                new Candidate("Stage History Candidate", "stage.history@example.test")
        );
        Application savedApplication = applicationRepository.saveAndFlush(
                new Application(savedCandidate, savedJob, "APP-TEST-STAGE-HISTORY-001")
        );
        Instant enteredAt = Instant.parse("2026-08-11T10:00:00Z");
        StageHistory stageHistory = new StageHistory(
                savedApplication,
                ApplicationStage.DOCUMENT_REVIEW,
                enteredAt
        );

        StageHistory savedStageHistory = stageHistoryRepository.saveAndFlush(stageHistory);
        entityManager.clear();
        StageHistory foundStageHistory = stageHistoryRepository.findById(savedStageHistory.getId()).orElseThrow();

        assertThat(foundStageHistory.getId()).isNotNull();
        assertThat(foundStageHistory.getApplication().getId()).isEqualTo(savedApplication.getId());
        assertThat(foundStageHistory.getStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
        assertThat(foundStageHistory.getEnteredAt()).isEqualTo(enteredAt);
        assertThat(foundStageHistory.getExitedAt()).isNull();
    }
}
