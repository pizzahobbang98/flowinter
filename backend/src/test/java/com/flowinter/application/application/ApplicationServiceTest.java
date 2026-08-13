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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({ApplicationService.class, ApplicationServiceTest.FixedClockConfiguration.class})
class ApplicationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-12T19:00:00Z");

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

        Application application = applicationService.create(candidate.getId(), job.getId(), "APP-TEST-CREATE-001");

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

        assertThatThrownBy(() -> applicationService.create(UUID.randomUUID(), job.getId(), "APP-TEST-MISSING-CANDIDATE"))
                .isInstanceOf(ApplicationCandidateNotFoundException.class);
    }

    @Test
    void rejectsMissingJob() {
        Candidate candidate = saveCandidate();

        assertThatThrownBy(() -> applicationService.create(candidate.getId(), UUID.randomUUID(), "APP-TEST-MISSING-JOB"))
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

    @Test
    void transitionsDocumentReviewToInterviewAndKeepsCurrentStageHistoryInSync() {
        Application application = createApplication();
        Instant previousEnteredAt = application.getCurrentStageEnteredAt();

        Application transitionedApplication = applicationService.transitionStage(
                application.getId(), ApplicationStage.INTERVIEW
        );

        assertThat(transitionedApplication.getCurrentStage()).isEqualTo(ApplicationStage.INTERVIEW);
        assertThat(transitionedApplication.getCurrentStageEnteredAt()).isAfter(previousEnteredAt);
        assertThat(stageHistoryRepository.findAll())
                .filteredOn(history -> history.getApplication().getId().equals(application.getId()))
                .filteredOn(history -> history.getStage() == ApplicationStage.DOCUMENT_REVIEW)
                .singleElement()
                .satisfies(history -> assertThat(history.getExitedAt())
                        .isEqualTo(transitionedApplication.getCurrentStageEnteredAt()));
        assertCurrentStageHistoryMatches(transitionedApplication);
    }

    @Test
    void transitionsInterviewToDecision() {
        Application application = transitionToInterview(createApplication());

        Application transitionedApplication = applicationService.transitionStage(
                application.getId(), ApplicationStage.DECISION
        );

        assertThat(transitionedApplication.getCurrentStage()).isEqualTo(ApplicationStage.DECISION);
        assertCurrentStageHistoryMatches(transitionedApplication);
    }

    @Test
    void transitionsDecisionToHired() {
        Application application = transitionToDecision(createApplication());

        Application transitionedApplication = applicationService.transitionStage(
                application.getId(), ApplicationStage.HIRED
        );

        assertThat(transitionedApplication.getCurrentStage()).isEqualTo(ApplicationStage.HIRED);
        assertCurrentStageHistoryMatches(transitionedApplication);
    }

    @Test
    void transitionsDecisionToRejected() {
        Application application = transitionToDecision(createApplication());

        Application transitionedApplication = applicationService.transitionStage(
                application.getId(), ApplicationStage.REJECTED
        );

        assertThat(transitionedApplication.getCurrentStage()).isEqualTo(ApplicationStage.REJECTED);
        assertCurrentStageHistoryMatches(transitionedApplication);
    }

    @Test
    void rejectsDocumentReviewToDecision() {
        assertInvalidTransition(createApplication(), ApplicationStage.DECISION);
    }

    @Test
    void rejectsDocumentReviewToHired() {
        assertInvalidTransition(createApplication(), ApplicationStage.HIRED);
    }

    @Test
    void rejectsInterviewToHired() {
        assertInvalidTransition(transitionToInterview(createApplication()), ApplicationStage.HIRED);
    }

    @Test
    void rejectsTransitionFromHired() {
        assertInvalidTransition(transitionToHired(createApplication()), ApplicationStage.REJECTED);
    }

    @Test
    void rejectsTransitionFromRejected() {
        assertInvalidTransition(transitionToRejected(createApplication()), ApplicationStage.HIRED);
    }

    @Test
    void rejectsTransitionToSameStage() {
        assertInvalidTransition(transitionToInterview(createApplication()), ApplicationStage.INTERVIEW);
    }

    @Test
    void rejectsMissingApplication() {
        assertThatThrownBy(() -> applicationService.transitionStage(
                UUID.randomUUID(), ApplicationStage.INTERVIEW
        )).isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void rejectsApplicationWithoutOpenStageHistory() {
        Candidate candidate = saveCandidate();
        Job job = saveJob("BE-001");
        Application application = applicationRepository.saveAndFlush(new Application(
                candidate,
                job,
                "APP-TEST-NO-HISTORY",
                ApplicationStage.DOCUMENT_REVIEW,
                Instant.parse("2026-08-12T00:00:00Z")
        ));

        assertThatThrownBy(() -> applicationService.transitionStage(
                application.getId(), ApplicationStage.INTERVIEW
        )).isInstanceOf(OpenStageHistoryNotFoundException.class);
    }

    @Test
    void calculatesExactlySeventyTwoHoursInCurrentStage() {
        Application application = createApplicationAt(FIXED_NOW.minus(Duration.ofHours(72)), "BE-003");

        assertThat(applicationService.calculateHoursInCurrentStage(application.getId())).isEqualTo(72);
    }

    @Test
    void truncatesFractionalHoursInCurrentStage() {
        Application application = createApplicationAt(
                FIXED_NOW.minus(Duration.ofHours(72).plusMinutes(59)),
                "BE-004"
        );

        assertThat(applicationService.calculateHoursInCurrentStage(application.getId())).isEqualTo(72);
    }

    @Test
    void returnsZeroWhenCurrentStageWasEnteredAtCurrentTime() {
        Application application = createApplicationAt(FIXED_NOW, "BE-005");

        assertThat(applicationService.calculateHoursInCurrentStage(application.getId())).isZero();
    }

    @Test
    void truncatesDurationsUnderOneHourToZero() {
        Application application = createApplicationAt(FIXED_NOW.minus(Duration.ofMinutes(59)), "BE-006");

        assertThat(applicationService.calculateHoursInCurrentStage(application.getId())).isZero();
    }

    @Test
    void rejectsMissingApplicationWhenCalculatingHoursInCurrentStage() {
        assertThatThrownBy(() -> applicationService.calculateHoursInCurrentStage(UUID.randomUUID()))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void rejectsFutureCurrentStageEnteredAt() {
        Application application = createApplicationAt(FIXED_NOW.plusSeconds(1), "BE-007");

        assertThatThrownBy(() -> applicationService.calculateHoursInCurrentStage(application.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Current stage enteredAt is in the future");
    }

    private void rejectsNewApplicationWhenCandidateHasActiveApplication(ApplicationStage stage) {
        Candidate candidate = saveCandidate();
        Job existingJob = saveJob("BE-001");
        Job newJob = saveJob("BE-002");
        applicationRepository.saveAndFlush(new Application(
                candidate,
                existingJob,
                "APP-TEST-EXISTING-" + stage,
                stage,
                java.time.Instant.parse("2026-08-12T00:00:00Z")
        ));

        assertThatThrownBy(() -> applicationService.create(candidate.getId(), newJob.getId(), "APP-TEST-NEW-" + stage))
                .isInstanceOf(ActiveApplicationAlreadyExistsException.class);
    }

    private void createsNewApplicationWhenExistingApplicationIsTerminal(ApplicationStage stage) {
        Candidate candidate = saveCandidate();
        Job previousJob = saveJob("BE-001");
        Job newJob = saveJob("BE-002");
        applicationRepository.saveAndFlush(new Application(
                candidate,
                previousJob,
                "APP-TEST-PREVIOUS-" + stage,
                stage,
                java.time.Instant.parse("2026-08-12T00:00:00Z")
        ));

        Application application = applicationService.create(candidate.getId(), newJob.getId(), "APP-TEST-NEW-" + stage);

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

    private Application createApplication() {
        Candidate candidate = saveCandidate();
        Job job = saveJob("BE-001");
        return applicationService.create(candidate.getId(), job.getId(), "APP-TEST-CREATE-" + UUID.randomUUID());
    }

    private Application createApplicationAt(Instant currentStageEnteredAt, String jobCode) {
        return applicationRepository.saveAndFlush(new Application(
                saveCandidate(),
                saveJob(jobCode),
                "APP-TEST-" + jobCode,
                ApplicationStage.DOCUMENT_REVIEW,
                currentStageEnteredAt
        ));
    }

    private Application transitionToInterview(Application application) {
        return applicationService.transitionStage(application.getId(), ApplicationStage.INTERVIEW);
    }

    private Application transitionToDecision(Application application) {
        return applicationService.transitionStage(
                transitionToInterview(application).getId(), ApplicationStage.DECISION
        );
    }

    private Application transitionToHired(Application application) {
        return applicationService.transitionStage(
                transitionToDecision(application).getId(), ApplicationStage.HIRED
        );
    }

    private Application transitionToRejected(Application application) {
        return applicationService.transitionStage(
                transitionToDecision(application).getId(), ApplicationStage.REJECTED
        );
    }

    private void assertInvalidTransition(Application application, ApplicationStage targetStage) {
        assertThatThrownBy(() -> applicationService.transitionStage(application.getId(), targetStage))
                .isInstanceOf(InvalidApplicationStageTransitionException.class);
    }

    private void assertCurrentStageHistoryMatches(Application application) {
        assertThat(stageHistoryRepository.findByApplicationIdAndExitedAtIsNull(application.getId()))
                .hasValueSatisfying(history -> {
                    assertThat(history.getStage()).isEqualTo(application.getCurrentStage());
                    assertThat(history.getEnteredAt()).isEqualTo(application.getCurrentStageEnteredAt());
                });
        assertThat(stageHistoryRepository.findAll())
                .filteredOn(history -> history.getApplication().getId().equals(application.getId()))
                .filteredOn(history -> history.getExitedAt() == null)
                .hasSize(1);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
