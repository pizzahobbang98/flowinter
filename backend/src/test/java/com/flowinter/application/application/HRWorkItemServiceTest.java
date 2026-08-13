package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.HRWorkItem;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.HRWorkItemStatus;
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
@Import(HRWorkItemService.class)
class HRWorkItemServiceTest {

    @Autowired
    private HRWorkItemService hrWorkItemService;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Test
    void countsPendingWorkItemsAndExcludesCompletedWorkItems() {
        Application application = createApplication("WORK-SERVICE-001");
        saveWorkItem(application, "interviewer assignment", HRWorkItemStatus.PENDING);
        saveWorkItem(application, "schedule confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(application, "result notification", HRWorkItemStatus.COMPLETED);

        assertThat(hrWorkItemService.countPending(application.getId())).isEqualTo(2);
    }

    @Test
    void returnsZeroWhenAllWorkItemsAreCompleted() {
        Application application = createApplication("WORK-SERVICE-002");
        saveWorkItem(application, "interviewer assignment", HRWorkItemStatus.COMPLETED);
        saveWorkItem(application, "schedule confirmation", HRWorkItemStatus.COMPLETED);

        assertThat(hrWorkItemService.countPending(application.getId())).isZero();
    }

    @Test
    void returnsZeroWhenApplicationHasNoWorkItems() {
        Application application = createApplication("WORK-SERVICE-003");

        assertThat(hrWorkItemService.countPending(application.getId())).isZero();
    }

    @Test
    void countsOnlyPendingWorkItemsForRequestedApplication() {
        Application applicationA = createApplication("WORK-SERVICE-004");
        Application applicationB = createApplication("WORK-SERVICE-005");
        saveWorkItem(applicationA, "interviewer assignment", HRWorkItemStatus.PENDING);
        saveWorkItem(applicationA, "schedule confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(applicationB, "interviewer assignment", HRWorkItemStatus.PENDING);
        saveWorkItem(applicationB, "schedule confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(applicationB, "result notification", HRWorkItemStatus.PENDING);

        assertThat(hrWorkItemService.countPending(applicationA.getId())).isEqualTo(2);
    }

    @Test
    void rejectsMissingApplication() {
        assertThatThrownBy(() -> hrWorkItemService.countPending(UUID.randomUUID()))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    private Application createApplication(String jobCode) {
        Job job = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Work Item Candidate", jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(new Application(candidate, job, "APP-TEST-" + jobCode));
    }

    private void saveWorkItem(Application application, String type, HRWorkItemStatus status) {
        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, type, status));
    }
}
