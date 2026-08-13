package com.flowinter.recruitmentrisk.application;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.ApplicationService;
import com.flowinter.application.application.HRWorkItemService;
import com.flowinter.application.application.InterviewerAssignmentService;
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
@Import({
        RecruitmentRiskContextService.class,
        ApplicationService.class,
        HRWorkItemService.class,
        InterviewerAssignmentService.class,
        RecruitmentRiskContextServiceTest.FixedClockConfiguration.class
})
class RecruitmentRiskContextServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-12T19:00:00Z");

    @Autowired
    private RecruitmentRiskContextService recruitmentRiskContextService;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Test
    void buildsRepresentativeRiskContextFromApplicationData() {
        Application application = createApplication(
                "RISK-CONTEXT-001",
                ApplicationStage.INTERVIEW,
                FIXED_NOW.minus(Duration.ofHours(72))
        );
        saveWorkItem(application, "interviewer assignment", HRWorkItemStatus.PENDING);
        saveWorkItem(application, "schedule confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(application, "feedback confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(application, "result notification", HRWorkItemStatus.COMPLETED);

        RecruitmentRiskContext context = recruitmentRiskContextService.build(application.getId());

        assertThat(context.applicationStage()).isEqualTo(ApplicationStage.INTERVIEW);
        assertThat(context.hoursInCurrentStage()).isEqualTo(72);
        assertThat(context.pendingWorkItemCount()).isEqualTo(3);
        assertThat(context.interviewerAssigned()).isFalse();
    }

    @Test
    void reportsAssignedWhenApplicationHasAnInterviewerAssignment() {
        Application application = createApplication(
                "RISK-CONTEXT-002",
                ApplicationStage.INTERVIEW,
                FIXED_NOW
        );
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(
                application, createInterviewer("interviewer-001@example.test")
        ));

        assertThat(recruitmentRiskContextService.build(application.getId()).interviewerAssigned()).isTrue();
    }

    @Test
    void reportsZeroPendingWorkItemsWhenAllWorkItemsAreCompleted() {
        Application application = createApplication(
                "RISK-CONTEXT-003",
                ApplicationStage.DOCUMENT_REVIEW,
                FIXED_NOW
        );
        saveWorkItem(application, "document check", HRWorkItemStatus.COMPLETED);

        RecruitmentRiskContext context = recruitmentRiskContextService.build(application.getId());

        assertThat(context.pendingWorkItemCount()).isZero();
        assertThat(context.applicationStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
    }

    @Test
    void excludesOtherApplicationWorkItemsAndAssignments() {
        Application applicationA = createApplication(
                "RISK-CONTEXT-004",
                ApplicationStage.INTERVIEW,
                FIXED_NOW
        );
        Application applicationB = createApplication(
                "RISK-CONTEXT-005",
                ApplicationStage.INTERVIEW,
                FIXED_NOW
        );
        saveWorkItem(applicationB, "interviewer assignment", HRWorkItemStatus.PENDING);
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(
                applicationB, createInterviewer("interviewer-002@example.test")
        ));

        RecruitmentRiskContext context = recruitmentRiskContextService.build(applicationA.getId());

        assertThat(context.pendingWorkItemCount()).isZero();
        assertThat(context.interviewerAssigned()).isFalse();
    }

    @Test
    void rejectsMissingApplication() {
        assertThatThrownBy(() -> recruitmentRiskContextService.build(UUID.randomUUID()))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    private Application createApplication(
            String jobCode,
            ApplicationStage stage,
            Instant currentStageEnteredAt
    ) {
        Job job = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Risk Context Candidate", jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(
                new Application(candidate, job, "APP-TEST-" + jobCode, stage, currentStageEnteredAt)
        );
    }

    private void saveWorkItem(Application application, String type, HRWorkItemStatus status) {
        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, type, status));
    }

    private InterviewerProfile createInterviewer(String email) {
        return interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                "Interviewer", email, "Platform", "Backend Engineer", true
        ));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
