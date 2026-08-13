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
        RecruitmentWorkPriorityCandidateService.class,
        ApplicationOperationQueryService.class,
        ApplicationService.class,
        HRWorkItemService.class,
        InterviewerAssignmentService.class,
        RecruitmentWorkPriorityCandidateServiceTest.FixedClockConfiguration.class
})
class RecruitmentWorkPriorityCandidateServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-13T00:00:00Z");

    @Autowired
    private RecruitmentWorkPriorityCandidateService candidateService;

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
    void selectsOnlyActiveApplicationsThatNeedAttentionWithoutDuplicates() {
        Application delayedAtBoundary = createApplication(
                "경계지연", "PRIORITY-001", ApplicationStage.DOCUMENT_REVIEW, 48
        );
        Application pendingWork = createApplication(
                "업무대기", "PRIORITY-002", ApplicationStage.DECISION, 12
        );
        savePendingWorkItems(pendingWork, 1);

        Application unassignedInterview = createApplication(
                "면접미배정", "PRIORITY-003", ApplicationStage.INTERVIEW, 24
        );

        Application multipleConditions = createApplication(
                "복합확인", "PRIORITY-004", ApplicationStage.INTERVIEW, 72
        );
        savePendingWorkItems(multipleConditions, 2);

        Application normalProgress = createApplication(
                "정상진행", "PRIORITY-005", ApplicationStage.INTERVIEW, 47
        );
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(
                normalProgress,
                interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                        "Interviewer", "interviewer-001@example.test", "Priority", "Engineer", true
                ))
        ));

        Application hiredApplication = createApplication(
                "최종채용", "PRIORITY-006", ApplicationStage.HIRED, 96
        );
        savePendingWorkItems(hiredApplication, 1);

        Application rejectedApplication = createApplication(
                "최종종료", "PRIORITY-007", ApplicationStage.REJECTED, 96
        );
        savePendingWorkItems(rejectedApplication, 1);

        List<RecruitmentWorkPriorityCandidate> candidates = candidateService.findCandidates();

        assertThat(candidates)
                .extracting(RecruitmentWorkPriorityCandidate::applicationId)
                .containsExactlyInAnyOrder(
                        delayedAtBoundary.getId(),
                        pendingWork.getId(),
                        unassignedInterview.getId(),
                        multipleConditions.getId()
                )
                .doesNotHaveDuplicates()
                .doesNotContain(normalProgress.getId(), hiredApplication.getId(), rejectedApplication.getId());
        assertThat(candidates)
                .filteredOn(candidate -> candidate.applicationId().equals(delayedAtBoundary.getId()))
                .singleElement()
                .satisfies(candidate -> {
                    assertThat(candidate.hoursInCurrentStage()).isEqualTo(48);
                    assertThat(candidate.pendingWorkItemCount()).isZero();
                });
        assertThat(candidates)
                .filteredOn(candidate -> candidate.applicationId().equals(pendingWork.getId()))
                .singleElement()
                .satisfies(candidate -> {
                    assertThat(candidate.hoursInCurrentStage()).isEqualTo(12);
                    assertThat(candidate.pendingWorkItemCount()).isEqualTo(1);
                });
        assertThat(candidates)
                .filteredOn(candidate -> candidate.applicationId().equals(unassignedInterview.getId()))
                .singleElement()
                .satisfies(candidate -> {
                    assertThat(candidate.currentStage()).isEqualTo(ApplicationStage.INTERVIEW);
                    assertThat(candidate.hoursInCurrentStage()).isEqualTo(24);
                    assertThat(candidate.pendingWorkItemCount()).isZero();
                    assertThat(candidate.interviewerAssigned()).isFalse();
                });
        assertThat(candidates)
                .filteredOn(candidate -> candidate.applicationId().equals(multipleConditions.getId()))
                .singleElement()
                .satisfies(candidate -> {
                    assertThat(candidate.hoursInCurrentStage()).isEqualTo(72);
                    assertThat(candidate.pendingWorkItemCount()).isEqualTo(2);
                    assertThat(candidate.interviewerAssigned()).isFalse();
                });
    }

    private Application createApplication(
            String candidateName,
            String jobCode,
            ApplicationStage stage,
            long hoursInCurrentStage
    ) {
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate(candidateName, jobCode.toLowerCase() + "@example.test")
        );
        Job job = jobRepository.saveAndFlush(
                new Job("Job " + jobCode, "Priority", jobCode, JobStatus.OPEN)
        );
        return applicationRepository.saveAndFlush(new Application(
                candidate,
                job,
                "APP-TEST-" + jobCode,
                stage,
                FIXED_NOW.minus(Duration.ofHours(hoursInCurrentStage))
        ));
    }

    private void savePendingWorkItems(Application application, int count) {
        for (int index = 0; index < count; index++) {
            hrWorkItemRepository.saveAndFlush(new HRWorkItem(
                    application,
                    "priority-work-" + index,
                    HRWorkItemStatus.PENDING
            ));
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
