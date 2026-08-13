package com.flowinter.application.application;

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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({
        ApplicationOperationQueryService.class,
        ApplicationService.class,
        HRWorkItemService.class,
        InterviewerAssignmentService.class,
        ApplicationOperationQueryServiceTest.FixedClockConfiguration.class
})
class ApplicationOperationQueryServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-12T19:00:00Z");

    @Autowired
    private ApplicationOperationQueryService applicationOperationQueryService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Test
    void returnsActiveApplicationsWithTheirOwnOperationalStateAndExcludesTerminalApplications() {
        Application interviewApplication = createApplication(
                "김지원",
                "Backend Engineer",
                "OPS-001",
                ApplicationStage.INTERVIEW,
                FIXED_NOW.minus(Duration.ofHours(73))
        );
        saveWorkItem(interviewApplication, HRWorkItemStatus.PENDING);
        saveWorkItem(interviewApplication, HRWorkItemStatus.PENDING);
        saveWorkItem(interviewApplication, HRWorkItemStatus.PENDING);
        saveWorkItem(interviewApplication, HRWorkItemStatus.COMPLETED);

        Application decisionApplication = createApplication(
                "이운영",
                "Product Manager",
                "OPS-002",
                ApplicationStage.DECISION,
                FIXED_NOW.minus(Duration.ofHours(4))
        );
        saveWorkItem(decisionApplication, HRWorkItemStatus.PENDING);
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(
                decisionApplication,
                interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                        "Interviewer", "interviewer-001@example.test", "Operations", "Operator", true
                ))
        ));

        Application documentReviewApplication = createApplication(
                "박서류",
                "Data Engineer",
                "OPS-003",
                ApplicationStage.DOCUMENT_REVIEW,
                FIXED_NOW.minus(Duration.ofHours(1))
        );
        Application hiredApplication = createApplication(
                "최채용",
                "Designer",
                "OPS-004",
                ApplicationStage.HIRED,
                FIXED_NOW.minus(Duration.ofHours(24))
        );
        Application rejectedApplication = createApplication(
                "정종료",
                "QA Engineer",
                "OPS-005",
                ApplicationStage.REJECTED,
                FIXED_NOW.minus(Duration.ofHours(24))
        );

        List<ApplicationOperationSummary> summaries = applicationOperationQueryService
                .findActiveApplications();

        assertThat(summaries)
                .extracting(ApplicationOperationSummary::applicationId)
                .containsExactlyInAnyOrder(
                        interviewApplication.getId(),
                        decisionApplication.getId(),
                        documentReviewApplication.getId()
                )
                .doesNotContain(hiredApplication.getId(), rejectedApplication.getId());
        assertThat(summaries)
                .filteredOn(summary -> summary.applicationId().equals(interviewApplication.getId()))
                .singleElement()
                .isEqualTo(new ApplicationOperationSummary(
                        interviewApplication.getId(),
                        "APP-TEST-OPS-001",
                        "김지원",
                        "ops-001@example.test",
                        "Backend Engineer",
                        ApplicationStage.INTERVIEW,
                        73,
                        3,
                        false
                ));
        assertThat(summaries)
                .filteredOn(summary -> summary.applicationId().equals(decisionApplication.getId()))
                .singleElement()
                .satisfies(summary -> {
                    assertThat(summary.candidateName()).isEqualTo("이운영");
                    assertThat(summary.candidateEmail()).isEqualTo("ops-002@example.test");
                    assertThat(summary.jobTitle()).isEqualTo("Product Manager");
                    assertThat(summary.pendingWorkItemCount()).isEqualTo(1);
                    assertThat(summary.interviewerAssigned()).isTrue();
                });
    }

    @Test
    void findsAnApplicationByItsOfficialApplicationCode() {
        Application application = createApplication(
                "박민수",
                "Backend Engineer",
                "OPS-BY-CODE",
                ApplicationStage.INTERVIEW,
                FIXED_NOW.minus(Duration.ofHours(18))
        );

        ApplicationOperationSummary summary = applicationOperationQueryService
                .findApplicationByCode("APP-TEST-OPS-BY-CODE");

        assertThat(summary.applicationId()).isEqualTo(application.getId());
        assertThat(summary.applicationCode()).isEqualTo("APP-TEST-OPS-BY-CODE");
        assertThat(summary.candidateName()).isEqualTo("박민수");
        assertThat(summary.candidateEmail()).isEqualTo("ops-by-code@example.test");
        assertThat(summary.jobTitle()).isEqualTo("Backend Engineer");
        assertThat(summary.currentStage()).isEqualTo(ApplicationStage.INTERVIEW);
    }

    private Application createApplication(
            String candidateName,
            String jobTitle,
            String jobCode,
            ApplicationStage stage,
            Instant enteredAt
    ) {
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate(candidateName, jobCode.toLowerCase() + "@example.test")
        );
        Job job = jobRepository.saveAndFlush(
                new Job(jobTitle, "Operations", jobCode, JobStatus.OPEN)
        );
        return applicationRepository.saveAndFlush(new Application(
                candidate, job, "APP-TEST-" + jobCode, stage, enteredAt
        ));
    }

    private void saveWorkItem(Application application, HRWorkItemStatus status) {
        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, "operation", status));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
