package com.flowinter.demo;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.HRWorkItem;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.HRWorkItemStatus;
import com.flowinter.application.domain.InterviewerAssignment;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import com.flowinter.application.domain.InterviewerProfile;
import com.flowinter.application.domain.InterviewerProfileRepository;
import com.flowinter.application.domain.StageHistory;
import com.flowinter.application.domain.StageHistoryRepository;
import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.Job;
import com.flowinter.job.domain.JobRepository;
import com.flowinter.job.domain.JobStatus;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
@EnableConfigurationProperties(DemoCalendarProperties.class)
public class DemoFixtureInitializer implements ApplicationRunner {

    private static final Map<String, String> APPLICATION_CODES_BY_CANDIDATE_EMAIL = Map.ofEntries(
            Map.entry("demo.kim.jiwon@flowinter.test", "APP-2026-000001"),
            Map.entry("demo.park.minsu@flowinter.test", "APP-2026-000002"),
            Map.entry("demo.lee.seoyeon@flowinter.test", "APP-2026-000003"),
            Map.entry("demo.choi.yujin@flowinter.test", "APP-2026-000004"),
            Map.entry("demo.yoon.closed@flowinter.test", "APP-2026-000005"),
            Map.entry("demo.minjun@flowinter.test", "APP-2026-000006"),
            Map.entry("demo.seoyun@flowinter.test", "APP-2026-000007"),
            Map.entry("demo.jihoon@flowinter.test", "APP-2026-000008"),
            Map.entry("demo.haeun@flowinter.test", "APP-2026-000009"),
            Map.entry("demo.doyoon@flowinter.test", "APP-2026-000010"),
            Map.entry("demo.subin@flowinter.test", "APP-2026-000011"),
            Map.entry("demo.hyunwoo@flowinter.test", "APP-2026-000012"),
            Map.entry("demo.yerin@flowinter.test", "APP-2026-000013"),
            Map.entry("demo.taeyoon@flowinter.test", "APP-2026-000014"),
            Map.entry("demo.jimin@flowinter.test", "APP-2026-000015"),
            Map.entry("demo.seojun@flowinter.test", "APP-2026-000016"),
            Map.entry("demo.harin@flowinter.test", "APP-2026-000017"),
            Map.entry("demo.minjae@flowinter.test", "APP-2026-000018"),
            Map.entry("demo.nayeon@flowinter.test", "APP-2026-000019"),
            Map.entry("demo.junho@flowinter.test", "APP-2026-000020"),
            Map.entry("demo.chaewon@flowinter.test", "APP-2026-000021"),
            Map.entry("demo.siu@flowinter.test", "APP-2026-000022"),
            Map.entry("demo.eunji@flowinter.test", "APP-2026-000023"),
            Map.entry("demo.woojin@flowinter.test", "APP-2026-000024"),
            Map.entry("demo.minseo@flowinter.test", "APP-2026-000025"),
            Map.entry("demo.jiho@flowinter.test", "APP-2026-000026"),
            Map.entry("demo.seohyun@flowinter.test", "APP-2026-000027"),
            Map.entry("demo.dohyun@flowinter.test", "APP-2026-000028"),
            Map.entry("demo.yujin@flowinter.test", "APP-2026-000029"),
            Map.entry("demo.minseok@flowinter.test", "APP-2026-000030"),
            Map.entry("demo.yewon@flowinter.test", "APP-2026-000031"),
            Map.entry("demo.hyunjoon@flowinter.test", "APP-2026-000032"),
            Map.entry("demo.sohee@flowinter.test", "APP-2026-000033"),
            Map.entry("demo.jaemin@flowinter.test", "APP-2026-000034"),
            Map.entry("demo.gaeun@flowinter.test", "APP-2026-000035")
    );

    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final StageHistoryRepository stageHistoryRepository;
    private final HRWorkItemRepository hrWorkItemRepository;
    private final InterviewerAssignmentRepository interviewerAssignmentRepository;
    private final InterviewerProfileRepository interviewerProfileRepository;
    private final DemoCalendarProperties demoCalendarProperties;
    private final Clock clock;

    public DemoFixtureInitializer(
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            StageHistoryRepository stageHistoryRepository,
            HRWorkItemRepository hrWorkItemRepository,
            InterviewerAssignmentRepository interviewerAssignmentRepository,
            InterviewerProfileRepository interviewerProfileRepository,
            DemoCalendarProperties demoCalendarProperties,
            Clock clock
    ) {
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.stageHistoryRepository = stageHistoryRepository;
        this.hrWorkItemRepository = hrWorkItemRepository;
        this.interviewerAssignmentRepository = interviewerAssignmentRepository;
        this.interviewerProfileRepository = interviewerProfileRepository;
        this.demoCalendarProperties = demoCalendarProperties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant now = clock.instant();
        Job backendEngineer = findOrCreateJob("Backend Engineer", "Platform", "DEMO-BE-001");
        Job aiEngineer = findOrCreateJob("AI Engineer", "AI Platform", "DEMO-AI-001");
        Job frontendEngineer = findOrCreateJob("Frontend Engineer", "Platform", "DEMO-FE-001");
        Job machineLearningEngineer = findOrCreateJob("Machine Learning Engineer", "AI Platform", "DEMO-ML-001");
        Job dataEngineer = findOrCreateJob("Data Engineer", "Data Platform", "DEMO-DE-001");
        Job mlopsEngineer = findOrCreateJob("MLOps Engineer", "AI Platform", "DEMO-MLOPS-001");
        Job devopsEngineer = findOrCreateJob("DevOps Engineer", "Platform", "DEMO-DEVOPS-001");
        Job qaEngineer = findOrCreateJob("QA Engineer", "Quality Engineering", "DEMO-QA-001");
        Job productManager = findOrCreateJob("Product Manager", "Product", "DEMO-PM-001");
        Job uxuiDesigner = findOrCreateJob("UX/UI Designer", "Design", "DEMO-UX-001");

        ensureDemoInterviewerProfiles();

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
        ensureInterviewerAssignments(
                normalInterview,
                List.of("demo.backend.lead@flowinter.test", "demo.backend.senior@flowinter.test")
        );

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
        ensureInterviewerAssignments(decision, List.of("demo.backend.lead@flowinter.test"));

        findOrCreateApplication(
                findOrCreateCandidate("윤종료", "demo.yoon.closed@flowinter.test"),
                aiEngineer,
                now.minus(Duration.ofHours(60)),
                now.minus(Duration.ofHours(54)),
                now.minus(Duration.ofHours(48)),
                now.minus(Duration.ofHours(42))
        );

        Map<String, Job> jobsByCode = Map.of(
                backendEngineer.getJobCode(), backendEngineer,
                aiEngineer.getJobCode(), aiEngineer,
                frontendEngineer.getJobCode(), frontendEngineer,
                machineLearningEngineer.getJobCode(), machineLearningEngineer,
                dataEngineer.getJobCode(), dataEngineer,
                mlopsEngineer.getJobCode(), mlopsEngineer,
                devopsEngineer.getJobCode(), devopsEngineer,
                qaEngineer.getJobCode(), qaEngineer,
                productManager.getJobCode(), productManager,
                uxuiDesigner.getJobCode(), uxuiDesigner
        );

        additionalApplicationSpecifications().forEach(specification -> {
            Application application = findOrCreateApplication(
                    findOrCreateCandidate(specification.candidateName(), specification.candidateEmail()),
                    jobsByCode.get(specification.jobCode()),
                    specification.currentStage(),
                    specification.hoursInCurrentStage(),
                    now
            );
            specification.pendingWorkItemTypes().forEach(type -> ensurePendingWorkItem(application, type));
            ensureInterviewerAssignments(application, specification.interviewerEmails());
        });
    }

    private List<DemoApplicationSpecification> additionalApplicationSpecifications() {
        return List.of(
                new DemoApplicationSpecification("정민준", "demo.minjun@flowinter.test", "DEMO-FE-001", ApplicationStage.DOCUMENT_REVIEW, 2, List.of(), List.of()),
                new DemoApplicationSpecification("한서윤", "demo.seoyun@flowinter.test", "DEMO-ML-001", ApplicationStage.DOCUMENT_REVIEW, 49, List.of(), List.of()),
                new DemoApplicationSpecification("오지훈", "demo.jihoon@flowinter.test", "DEMO-DE-001", ApplicationStage.DOCUMENT_REVIEW, 12, List.of("portfolio review"), List.of()),
                new DemoApplicationSpecification("송하은", "demo.haeun@flowinter.test", "DEMO-MLOPS-001", ApplicationStage.DOCUMENT_REVIEW, 58, List.of("resume review", "technical profile check"), List.of()),
                new DemoApplicationSpecification("임도윤", "demo.doyoon@flowinter.test", "DEMO-DEVOPS-001", ApplicationStage.DOCUMENT_REVIEW, 5, List.of(), List.of()),
                new DemoApplicationSpecification("조수빈", "demo.subin@flowinter.test", "DEMO-QA-001", ApplicationStage.DOCUMENT_REVIEW, 24, List.of("resume review"), List.of()),
                new DemoApplicationSpecification("신현우", "demo.hyunwoo@flowinter.test", "DEMO-PM-001", ApplicationStage.DOCUMENT_REVIEW, 81, List.of(), List.of()),
                new DemoApplicationSpecification("강예린", "demo.yerin@flowinter.test", "DEMO-UX-001", ApplicationStage.DOCUMENT_REVIEW, 18, List.of(), List.of()),

                new DemoApplicationSpecification("문태윤", "demo.taeyoon@flowinter.test", "DEMO-BE-001", ApplicationStage.INTERVIEW, 8, List.of(), List.of("demo.backend.lead@flowinter.test")),
                new DemoApplicationSpecification("배지민", "demo.jimin@flowinter.test", "DEMO-FE-001", ApplicationStage.INTERVIEW, 31, List.of(), List.of("demo.backend.senior@flowinter.test")),
                new DemoApplicationSpecification("윤서준", "demo.seojun@flowinter.test", "DEMO-AI-001", ApplicationStage.INTERVIEW, 52, List.of(), List.of("demo.ai.lead@flowinter.test", "demo.ml.engineer@flowinter.test")),
                new DemoApplicationSpecification("장하린", "demo.harin@flowinter.test", "DEMO-ML-001", ApplicationStage.INTERVIEW, 18, List.of("interview feedback request"), List.of("demo.ml.engineer@flowinter.test")),
                new DemoApplicationSpecification("홍민재", "demo.minjae@flowinter.test", "DEMO-DE-001", ApplicationStage.INTERVIEW, 40, List.of("interview feedback request", "skills matrix review"), List.of("demo.data.lead@flowinter.test")),
                new DemoApplicationSpecification("유나연", "demo.nayeon@flowinter.test", "DEMO-MLOPS-001", ApplicationStage.INTERVIEW, 12, List.of(), List.of()),
                new DemoApplicationSpecification("안준호", "demo.junho@flowinter.test", "DEMO-DEVOPS-001", ApplicationStage.INTERVIEW, 64, List.of("interviewer assignment"), List.of()),
                new DemoApplicationSpecification("권채원", "demo.chaewon@flowinter.test", "DEMO-QA-001", ApplicationStage.INTERVIEW, 24, List.of(), List.of("demo.qa.lead@flowinter.test")),
                new DemoApplicationSpecification("황시우", "demo.siu@flowinter.test", "DEMO-PM-001", ApplicationStage.INTERVIEW, 5, List.of("interview guide preparation", "schedule confirmation", "interview feedback request"), List.of("demo.product.lead@flowinter.test")),
                new DemoApplicationSpecification("고은지", "demo.eunji@flowinter.test", "DEMO-UX-001", ApplicationStage.INTERVIEW, 40, List.of(), List.of("demo.design.lead@flowinter.test")),
                new DemoApplicationSpecification("전우진", "demo.woojin@flowinter.test", "DEMO-BE-001", ApplicationStage.INTERVIEW, 8, List.of("schedule confirmation"), List.of()),
                new DemoApplicationSpecification("서민서", "demo.minseo@flowinter.test", "DEMO-FE-001", ApplicationStage.INTERVIEW, 96, List.of("interviewer assignment", "schedule confirmation"), List.of()),

                new DemoApplicationSpecification("노지호", "demo.jiho@flowinter.test", "DEMO-AI-001", ApplicationStage.DECISION, 2, List.of(), List.of()),
                new DemoApplicationSpecification("백서현", "demo.seohyun@flowinter.test", "DEMO-ML-001", ApplicationStage.DECISION, 31, List.of("decision approval"), List.of()),
                new DemoApplicationSpecification("남도현", "demo.dohyun@flowinter.test", "DEMO-DE-001", ApplicationStage.DECISION, 52, List.of(), List.of()),
                new DemoApplicationSpecification("심유진", "demo.yujin@flowinter.test", "DEMO-MLOPS-001", ApplicationStage.DECISION, 18, List.of("reference check", "decision approval"), List.of()),
                new DemoApplicationSpecification("류민석", "demo.minseok@flowinter.test", "DEMO-DEVOPS-001", ApplicationStage.DECISION, 40, List.of(), List.of()),
                new DemoApplicationSpecification("차예원", "demo.yewon@flowinter.test", "DEMO-QA-001", ApplicationStage.DECISION, 58, List.of("decision approval"), List.of()),
                new DemoApplicationSpecification("주현준", "demo.hyunjoon@flowinter.test", "DEMO-PM-001", ApplicationStage.DECISION, 24, List.of("reference check", "decision approval", "offer review"), List.of()),

                new DemoApplicationSpecification("양소희", "demo.sohee@flowinter.test", "DEMO-UX-001", ApplicationStage.REJECTED, 12, List.of(), List.of()),
                new DemoApplicationSpecification("성재민", "demo.jaemin@flowinter.test", "DEMO-BE-001", ApplicationStage.HIRED, 24, List.of(), List.of()),
                new DemoApplicationSpecification("진가은", "demo.gaeun@flowinter.test", "DEMO-FE-001", ApplicationStage.REJECTED, 36, List.of(), List.of())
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

    private void ensureDemoInterviewerProfiles() {
        List.of(
                new DemoInterviewerProfile("김도현", "demo.backend.lead@flowinter.test", "Platform", "Backend Lead", true),
                new DemoInterviewerProfile("박준영", "demo.backend.senior@flowinter.test", "Platform", "Senior Backend Engineer", true),
                new DemoInterviewerProfile("이수민", "demo.backend.engineer@flowinter.test", "Platform", "Backend Engineer", true),
                new DemoInterviewerProfile("한지아", "demo.ai.lead@flowinter.test", "AI Platform", "AI Engineering Lead", true),
                new DemoInterviewerProfile("정우성", "demo.ml.engineer@flowinter.test", "AI Platform", "Machine Learning Engineer", true),
                new DemoInterviewerProfile("이도윤", "demo.data.lead@flowinter.test", "Data Platform", "Data Engineering Lead", true),
                new DemoInterviewerProfile("박세진", "demo.data.senior@flowinter.test", "Data Platform", "Senior Data Engineer", true),
                new DemoInterviewerProfile("김하늘", "demo.qa.lead@flowinter.test", "Quality Engineering", "QA Lead", true),
                new DemoInterviewerProfile("오민석", "demo.qa.engineer@flowinter.test", "Quality Engineering", "QA Engineer", true),
                new DemoInterviewerProfile("윤지호", "demo.product.lead@flowinter.test", "Product", "Product Lead", true),
                new DemoInterviewerProfile("신예은", "demo.product.manager@flowinter.test", "Product", "Product Manager", true),
                new DemoInterviewerProfile("최하린", "demo.design.lead@flowinter.test", "Design", "Design Lead", true),
                new DemoInterviewerProfile("문서윤", "demo.uxui.designer@flowinter.test", "Design", "UX/UI Designer", true)
        ).forEach(profile -> {
            InterviewerProfile interviewerProfile = interviewerProfileRepository.findByEmail(profile.email())
                    .orElseGet(() -> interviewerProfileRepository.save(new InterviewerProfile(
                            profile.name(),
                            profile.email(),
                            profile.departmentName(),
                            profile.roleTitle(),
                            profile.interviewerEligible()
                    )));
            configureGoogleCalendar(interviewerProfile);
        });
    }

    private void configureGoogleCalendar(InterviewerProfile interviewerProfile) {
        String googleCalendarId = switch (interviewerProfile.getEmail()) {
            case "demo.backend.lead@flowinter.test" -> demoCalendarProperties.backendLeadId();
            case "demo.backend.senior@flowinter.test" -> demoCalendarProperties.backendSeniorId();
            case "demo.ai.lead@flowinter.test" -> demoCalendarProperties.aiLeadId();
            case "demo.ml.engineer@flowinter.test" -> demoCalendarProperties.mlEngineerId();
            default -> null;
        };
        if (googleCalendarId != null && !googleCalendarId.isBlank()) {
            interviewerProfile.configureGoogleCalendar(googleCalendarId);
        }
    }

    private Application findOrCreateApplication(
            Candidate candidate,
            Job job,
            Instant documentReviewEnteredAt,
            Instant interviewEnteredAt,
            Instant decisionEnteredAt,
            Instant rejectedEnteredAt
    ) {
        return findOrCreateApplication(
                candidate,
                job,
                documentReviewEnteredAt,
                interviewEnteredAt,
                decisionEnteredAt,
                rejectedEnteredAt,
                rejectedEnteredAt == null ? null : ApplicationStage.REJECTED
        );
    }

    private Application findOrCreateApplication(
            Candidate candidate,
            Job job,
            ApplicationStage currentStage,
            long hoursInCurrentStage,
            Instant now
    ) {
        Instant currentStageEnteredAt = now.minus(Duration.ofHours(hoursInCurrentStage));
        Instant documentReviewEnteredAt = currentStageEnteredAt;
        Instant interviewEnteredAt = null;
        Instant decisionEnteredAt = null;
        Instant terminalEnteredAt = null;

        if (currentStage != ApplicationStage.DOCUMENT_REVIEW) {
            documentReviewEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(24));
            interviewEnteredAt = currentStageEnteredAt;
        }
        if (currentStage == ApplicationStage.DECISION || currentStage.isTerminal()) {
            documentReviewEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(48));
            interviewEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(24));
            decisionEnteredAt = currentStageEnteredAt;
        }
        if (currentStage.isTerminal()) {
            documentReviewEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(72));
            interviewEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(48));
            decisionEnteredAt = currentStageEnteredAt.minus(Duration.ofHours(24));
            terminalEnteredAt = currentStageEnteredAt;
        }

        return findOrCreateApplication(
                candidate,
                job,
                documentReviewEnteredAt,
                interviewEnteredAt,
                decisionEnteredAt,
                terminalEnteredAt,
                currentStage.isTerminal() ? currentStage : null
        );
    }

    private Application findOrCreateApplication(
            Candidate candidate,
            Job job,
            Instant documentReviewEnteredAt,
            Instant interviewEnteredAt,
            Instant decisionEnteredAt,
            Instant terminalEnteredAt,
            ApplicationStage terminalStage
    ) {
        ApplicationStage currentStage = terminalEnteredAt != null
                ? terminalStage
                : decisionEnteredAt != null
                        ? ApplicationStage.DECISION
                        : interviewEnteredAt != null
                                ? ApplicationStage.INTERVIEW
                                : ApplicationStage.DOCUMENT_REVIEW;
        Instant currentStageEnteredAt = terminalEnteredAt != null
                ? terminalEnteredAt
                : decisionEnteredAt != null
                        ? decisionEnteredAt
                        : interviewEnteredAt != null
                                ? interviewEnteredAt
                                : documentReviewEnteredAt;

        return applicationRepository.findByCandidateIdAndJobId(candidate.getId(), job.getId())
                .map(application -> refreshActiveDemoApplication(
                        application,
                        currentStage,
                        currentStageEnteredAt
                ))
                .orElseGet(() -> createApplication(
                        candidate,
                        job,
                        documentReviewEnteredAt,
                        interviewEnteredAt,
                        decisionEnteredAt,
                        terminalEnteredAt,
                        terminalStage
                ));
    }

    private Application refreshActiveDemoApplication(
            Application application,
            ApplicationStage currentStage,
            Instant currentStageEnteredAt
    ) {
        if (!currentStage.isTerminal()) {
            application.changeStage(currentStage, currentStageEnteredAt);
        }

        return application;
    }

    private Application createApplication(
            Candidate candidate,
            Job job,
            Instant documentReviewEnteredAt,
            Instant interviewEnteredAt,
            Instant decisionEnteredAt,
            Instant terminalEnteredAt,
            ApplicationStage terminalStage
    ) {
        Application application = applicationRepository.save(new Application(
                candidate,
                job,
                applicationCodeFor(candidate),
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
        if (terminalEnteredAt != null) {
            transition(application, currentHistory, terminalStage, terminalEnteredAt);
        }

        return application;
    }

    private String applicationCodeFor(Candidate candidate) {
        String applicationCode = APPLICATION_CODES_BY_CANDIDATE_EMAIL.get(candidate.getEmail());
        if (applicationCode == null) {
            throw new IllegalStateException("Demo application code is missing: " + candidate.getEmail());
        }
        return applicationCode;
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

    private void ensureInterviewerAssignments(Application application, List<String> interviewerEmails) {
        interviewerEmails.forEach(email -> ensureInterviewerAssignment(application, findInterviewerProfile(email)));
    }

    private InterviewerProfile findInterviewerProfile(String email) {
        return interviewerProfileRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(
                        "Demo interviewer profile is missing: " + email
                ));
    }

    private void ensureInterviewerAssignment(Application application, InterviewerProfile interviewerProfile) {
        if (!application.getJob().getDepartmentName().equals(interviewerProfile.getDepartmentName())) {
            throw new IllegalStateException(
                    "Demo interviewer department does not match application job: "
                            + interviewerProfile.getEmail()
            );
        }
        if (!interviewerAssignmentRepository.existsByApplicationIdAndInterviewerProfileId(
                application.getId(), interviewerProfile.getId()
        )) {
            interviewerAssignmentRepository.save(new InterviewerAssignment(application, interviewerProfile));
        }
    }

    private record DemoApplicationSpecification(
            String candidateName,
            String candidateEmail,
            String jobCode,
            ApplicationStage currentStage,
            long hoursInCurrentStage,
            List<String> pendingWorkItemTypes,
            List<String> interviewerEmails
    ) {
    }

    private record DemoInterviewerProfile(
            String name,
            String email,
            String departmentName,
            String roleTitle,
            boolean interviewerEligible
    ) {
    }
}
