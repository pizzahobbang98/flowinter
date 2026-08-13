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
@Import({HRWorkItemService.class, ApplicationPendingWorkItemQueryService.class})
class ApplicationPendingWorkItemQueryServiceTest {

    @Autowired
    private ApplicationPendingWorkItemQueryService applicationPendingWorkItemQueryService;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Test
    void returnsOnlyThreePendingWorkItemsForTheRequestedApplication() {
        Application requestedApplication = createApplication("PENDING-WORK-ITEM-001");
        Application otherApplication = createApplication("PENDING-WORK-ITEM-002");
        saveWorkItem(requestedApplication, "interviewer assignment", HRWorkItemStatus.PENDING);
        saveWorkItem(requestedApplication, "schedule confirmation", HRWorkItemStatus.PENDING);
        saveWorkItem(requestedApplication, "feedback follow-up", HRWorkItemStatus.PENDING);
        saveWorkItem(requestedApplication, "result notification", HRWorkItemStatus.COMPLETED);
        saveWorkItem(otherApplication, "interviewer assignment", HRWorkItemStatus.PENDING);

        ApplicationPendingWorkItemsResponse response = applicationPendingWorkItemQueryService
                .findPendingWorkItems(requestedApplication.getId());

        assertThat(response.workItems()).hasSize(3);
        assertThat(response.workItems())
                .extracting(PendingHRWorkItem::type)
                .containsExactlyInAnyOrder(
                        "interviewer assignment",
                        "schedule confirmation",
                        "feedback follow-up"
                );
        assertThat(response.workItems())
                .extracting(PendingHRWorkItem::status)
                .containsOnly(HRWorkItemStatus.PENDING);
    }

    @Test
    void returnsAnEmptyListWhenTheApplicationHasNoPendingWorkItems() {
        Application application = createApplication("PENDING-WORK-ITEM-003");
        saveWorkItem(application, "result notification", HRWorkItemStatus.COMPLETED);

        ApplicationPendingWorkItemsResponse response = applicationPendingWorkItemQueryService
                .findPendingWorkItems(application.getId());

        assertThat(response.workItems()).isEmpty();
    }

    @Test
    void rejectsAnUnknownApplication() {
        assertThatThrownBy(() -> applicationPendingWorkItemQueryService.findPendingWorkItems(
                UUID.randomUUID()
        )).isInstanceOf(ApplicationNotFoundException.class);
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
