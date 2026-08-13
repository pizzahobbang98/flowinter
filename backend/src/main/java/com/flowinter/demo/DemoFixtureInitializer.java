package com.flowinter.demo;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.HRWorkItem;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.HRWorkItemStatus;
import com.flowinter.application.domain.InterviewerAssignment;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import com.flowinter.application.domain.StageHistory;
import com.flowinter.application.domain.StageHistoryRepository;
import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.Job;
import com.flowinter.job.domain.JobRepository;
import com.flowinter.job.domain.JobStatus;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Component
@Profile("demo")
public class DemoFixtureInitializer implements ApplicationRunner {

    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final StageHistoryRepository stageHistoryRepository;
    private final HRWorkItemRepository hrWorkItemRepository;
    private final InterviewerAssignmentRepository interviewerAssignmentRepository;
    private final Clock clock;

    public DemoFixtureInitializer(
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            StageHistoryRepository stageHistoryRepository,
            HRWorkItemRepository hrWorkItemRepository,
            InterviewerAssignmentRepository interviewerAssignmentRepository,
            Clock clock
    ) {
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.stageHistoryRepository = stageHistoryRepository;
        this.hrWorkItemRepository = hrWorkItemRepository;
        this.interviewerAssignmentRepository = interviewerAssignmentRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant now = clock.instant();
        Job backendEngineer = findOrCreateJob("Backend Engineer", "Platform", "DEMO-BE-001");
        Job aiEngineer = findOrCreateJob("AI Engineer", "AI Platform", "DEMO-AI-001");

        Application riskApplication = findOrCreateApplication(
                findOrCreateCandidate("김지원", "demo.kim.jiwon@flowinter.test"),
                backendEngineer,
                now.minus(Duration.ofHours(96)),
                now.minus(Duration.ofHours(73)),
                null,
                null
        );
        ensurePendingWorkItem(riskApplication, "interviewer assignment");
        ensurePendingWorkItem(riskApplication, "schedule confirmation");
        ensurePendingWorkItem(riskApplication, "feedback follow-up");

        Application normalInterview = findOrCreateApplication(
                findOrCreateCandidate("박민수", "demo.park.minsu@flowinter.test"),
                backendEngineer,
                now.minus(Duration.ofHours(28)),
                now.minus(Duration.ofHours(18)),
                null,
                null
        );
        ensureInterviewerAssignment(normalInterview, "demo-interviewer-001");

        Application documentReview = findOrCreateApplication(
                findOrCreateCandidate("이서연", "demo.lee.seoyeon@flowinter.test"),
                aiEngineer,
                now.minus(Duration.ofHours(8)),
                null,
                null,
                null
        );
        ensurePendingWorkItem(documentReview, "resume review");

        Application decision = findOrCreateApplication(
                findOrCreateCandidate("최유진", "demo.choi.yujin@flowinter.test"),
                backendEngineer,
                now.minus(Duration.ofHours(36)),
                now.minus(Duration.ofHours(24)),
                now.minus(Duration.ofHours(6)),
                null
        );
        ensurePendingWorkItem(decision, "decision approval");
        ensureInterviewerAssignment(decision, "demo-interviewer-002");

        findOrCreateApplication(
                findOrCreateCandidate("윤종료", "demo.yoon.closed@flowinter.test"),
                aiEngineer,
                now.minus(Duration.ofHours(60)),
                now.minus(Duration.ofHours(54)),
                now.minus(Duration.ofHours(48)),
                now.minus(Duration.ofHours(42))
        );
    }

    private Candidate findOrCreateCandidate(String name, String email) {
        return candidateRepository.findByEmail(email)
                .orElseGet(() -> candidateRepository.save(new Candidate(name, email)));
    }

    private Job findOrCreateJob(String title, String departmentName, String jobCode) {
        return jobRepository.findByJobCode(jobCode)
                .orElseGet(() -> jobRepository.save(new Job(title, departmentName, jobCode, JobStatus.OPEN)));
    }

    private Application findOrCreateApplication(
            Candidate candidate,
            Job job,
            Instant documentReviewEnteredAt,
            Instant interviewEnteredAt,
            Instant decisionEnteredAt,
            Instant rejectedEnteredAt
    ) {
        return applicationRepository.findByCandidateIdAndJobId(candidate.getId(), job.getId())
                .orElseGet(() -> createApplication(
                        candidate,
                        job,
                        documentReviewEnteredAt,
                        interviewEnteredAt,
                        decisionEnteredAt,
                        rejectedEnteredAt
                ));
    }

    private Application createApplication(
            Candidate candidate,
            Job job,
            Instant documentReviewEnteredAt,
            Instant interviewEnteredAt,
            Instant decisionEnteredAt,
            Instant rejectedEnteredAt
    ) {
        Application application = applicationRepository.save(new Application(
                candidate,
                job,
                ApplicationStage.DOCUMENT_REVIEW,
                documentReviewEnteredAt
        ));
        StageHistory currentHistory = stageHistoryRepository.save(new StageHistory(
                application,
                ApplicationStage.DOCUMENT_REVIEW,
                documentReviewEnteredAt
        ));

        if (interviewEnteredAt == null) {
            return application;
        }

        currentHistory = transition(application, currentHistory, ApplicationStage.INTERVIEW, interviewEnteredAt);
        if (decisionEnteredAt == null) {
            return application;
        }

        currentHistory = transition(application, currentHistory, ApplicationStage.DECISION, decisionEnteredAt);
        if (rejectedEnteredAt != null) {
            transition(application, currentHistory, ApplicationStage.REJECTED, rejectedEnteredAt);
        }

        return application;
    }

    private StageHistory transition(
            Application application,
            StageHistory currentHistory,
            ApplicationStage targetStage,
            Instant enteredAt
    ) {
        currentHistory.exit(enteredAt);
        application.changeStage(targetStage, enteredAt);
        return stageHistoryRepository.save(new StageHistory(application, targetStage, enteredAt));
    }

    private void ensurePendingWorkItem(Application application, String type) {
        if (!hrWorkItemRepository.existsByApplicationIdAndTypeAndStatus(
                application.getId(), type, HRWorkItemStatus.PENDING
        )) {
            hrWorkItemRepository.save(new HRWorkItem(application, type, HRWorkItemStatus.PENDING));
        }
    }

    private void ensureInterviewerAssignment(Application application, String interviewerReference) {
        if (!interviewerAssignmentRepository.existsByApplicationIdAndInterviewerReference(
                application.getId(), interviewerReference
        )) {
            interviewerAssignmentRepository.save(
                    new InterviewerAssignment(application, interviewerReference)
            );
        }
    }
}
