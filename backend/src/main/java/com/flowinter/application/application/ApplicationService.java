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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class ApplicationService {

    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final StageHistoryRepository stageHistoryRepository;
    private final Clock clock;

    public ApplicationService(
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            StageHistoryRepository stageHistoryRepository,
            Clock clock
    ) {
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.stageHistoryRepository = stageHistoryRepository;
        this.clock = clock;
    }

    @Transactional
    public Application create(UUID candidateId, UUID jobId, String applicationCode) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ApplicationCandidateNotFoundException(candidateId));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApplicationJobNotFoundException(jobId));

        if (applicationRepository.existsByCandidateIdAndCurrentStageIn(
                candidateId,
                ApplicationStage.activeStages()
        )) {
            throw new ActiveApplicationAlreadyExistsException(candidateId);
        }

        Instant enteredAt = Instant.now();
        Application application = applicationRepository.save(new Application(
                candidate,
                job,
                applicationCode,
                ApplicationStage.DOCUMENT_REVIEW,
                enteredAt
        ));
        stageHistoryRepository.save(new StageHistory(
                application,
                ApplicationStage.DOCUMENT_REVIEW,
                enteredAt
        ));

        return application;
    }

    @Transactional
    public Application transitionStage(UUID applicationId, ApplicationStage targetStage) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        if (!isAllowedTransition(application.getCurrentStage(), targetStage)) {
            throw new InvalidApplicationStageTransitionException(
                    application.getCurrentStage(), targetStage
            );
        }

        StageHistory currentStageHistory = stageHistoryRepository
                .findByApplicationIdAndExitedAtIsNull(applicationId)
                .orElseThrow(() -> new OpenStageHistoryNotFoundException(applicationId));

        Instant transitionedAt = Instant.now();
        currentStageHistory.exit(transitionedAt);
        stageHistoryRepository.save(new StageHistory(application, targetStage, transitionedAt));
        application.changeStage(targetStage, transitionedAt);

        return application;
    }

    @Transactional(readOnly = true)
    public long calculateHoursInCurrentStage(UUID applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return calculateHoursInCurrentStage(application);
    }

    public long calculateHoursInCurrentStage(Application application) {
        Instant now = clock.instant();

        if (application.getCurrentStageEnteredAt().isAfter(now)) {
            throw new IllegalStateException(
                    "Current stage enteredAt is in the future for application: " + application.getId()
            );
        }

        return Duration.between(application.getCurrentStageEnteredAt(), now).toHours();
    }

    private boolean isAllowedTransition(ApplicationStage currentStage, ApplicationStage targetStage) {
        if (currentStage.isTerminal()) {
            return false;
        }

        return switch (currentStage) {
            case DOCUMENT_REVIEW -> targetStage == ApplicationStage.INTERVIEW;
            case INTERVIEW -> targetStage == ApplicationStage.DECISION;
            case DECISION -> targetStage == ApplicationStage.HIRED
                    || targetStage == ApplicationStage.REJECTED;
            case HIRED, REJECTED -> false;
        };
    }
}
