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

import java.time.Instant;
import java.util.UUID;

@Service
public class ApplicationService {

    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final StageHistoryRepository stageHistoryRepository;

    public ApplicationService(
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            StageHistoryRepository stageHistoryRepository
    ) {
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.stageHistoryRepository = stageHistoryRepository;
    }

    @Transactional
    public Application create(UUID candidateId, UUID jobId) {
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
}
