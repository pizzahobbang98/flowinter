package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.StageHistory;
import com.flowinter.application.domain.StageHistoryRepository;
import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.Job;
import com.flowinter.job.domain.JobRepository;
import com.flowinter.job.domain.JobStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(ApplicationService.class)
class ApplicationServiceTest {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private StageHistoryRepository stageHistoryRepository;

    @Test
    void createsDocumentReviewApplicationAndInitialStageHistory() {
        Candidate candidate = saveCandidate();
        Job job = saveJob("BE-001");

        Application application = applicationService.create(candidate.getId(), job.getId());

        StageHistory stageHistory = stageHistoryRepository.findAll().getFirst();
        assertThat(application.getCandidate().getId()).isEqualTo(candidate.getId());
        assertThat(application.getJob().getId()).isEqualTo(job.getId());
        assertThat(application.getCurrentStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
        assertThat(application.getCurrentStageEnteredAt()).isNotNull();
        assertThat(stageHistory.getApplication().getId()).isEqualTo(application.getId());
        assertThat(stageHistory.getStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
        assertThat(stageHistory.getEnteredAt()).isEqualTo(application.getCurrentStageEnteredAt());
        assertThat(stageHistory.getExitedAt()).isNull();
    }

    @Test
    void rejectsMissingCandidate() {
        Job job = saveJob("BE-001");

        assertThatThrownBy(() -> applicationService.create(UUID.randomUUID(), job.getId()))
                .isInstanceOf(ApplicationCandidateNotFoundException.class);
    }

    @Test
    void rejectsMissingJob() {
        Candidate candidate = saveCandidate();

        assertThatThrownBy(() -> applicationService.create(candidate.getId(), UUID.randomUUID()))
                .isInstanceOf(ApplicationJobNotFoundException.class);
    }

    @Test
    void rejectsNewApplicationWhenCandidateHasDocumentReviewApplication() {
        rejectsNewApplicationWhenCandidateHasActiveApplication(ApplicationStage.DOCUMENT_REVIEW);
    }

    @Test
    void rejectsNewApplicationWhenCandidateHasInterviewApplication() {
        rejectsNewApplicationWhenCandidateHasActiveApplication(ApplicationStage.INTERVIEW);
    }

    @Test
    void rejectsNewApplicationWhenCandidateHasDecisionApplication() {
        rejectsNewApplicationWhenCandidateHasActiveApplication(ApplicationStage.DECISION);
    }

    @Test
    void createsNewApplicationWhenExistingApplicationIsRejected() {
        createsNewApplicationWhenExistingApplicationIsTerminal(ApplicationStage.REJECTED);
    }

    @Test
    void createsNewApplicationWhenExistingApplicationIsHired() {
        createsNewApplicationWhenExistingApplicationIsTerminal(ApplicationStage.HIRED);
    }

    private void rejectsNewApplicationWhenCandidateHasActiveApplication(ApplicationStage stage) {
        Candidate candidate = saveCandidate();
        Job existingJob = saveJob("BE-001");
        Job newJob = saveJob("BE-002");
        applicationRepository.saveAndFlush(new Application(
                candidate,
                existingJob,
                stage,
                java.time.Instant.parse("2026-08-12T00:00:00Z")
        ));

        assertThatThrownBy(() -> applicationService.create(candidate.getId(), newJob.getId()))
                .isInstanceOf(ActiveApplicationAlreadyExistsException.class);
    }

    private void createsNewApplicationWhenExistingApplicationIsTerminal(ApplicationStage stage) {
        Candidate candidate = saveCandidate();
        Job previousJob = saveJob("BE-001");
        Job newJob = saveJob("BE-002");
        applicationRepository.saveAndFlush(new Application(
                candidate,
                previousJob,
                stage,
                java.time.Instant.parse("2026-08-12T00:00:00Z")
        ));

        Application application = applicationService.create(candidate.getId(), newJob.getId());

        assertThat(application.getJob().getId()).isEqualTo(newJob.getId());
        assertThat(application.getCurrentStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
    }

    private Candidate saveCandidate() {
        return candidateRepository.saveAndFlush(new Candidate("김지원", "j.support@example.test"));
    }

    private Job saveJob(String jobCode) {
        return jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", jobCode, JobStatus.OPEN)
        );
    }
}
