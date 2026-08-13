package com.flowinter.application.domain;

import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.Job;
import com.flowinter.job.domain.JobRepository;
import com.flowinter.job.domain.JobStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class HRWorkItemRepositoryTest {

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesWorkItemWithApplicationRelationshipDefaultStatusAndTimestamps() {
        Instant beforeSave = Instant.now();
        Application application = createApplication("WORK-001");

        HRWorkItem savedWorkItem = hrWorkItemRepository.saveAndFlush(
                new HRWorkItem(application, "interviewer assignment")
        );
        entityManager.clear();
        HRWorkItem foundWorkItem = hrWorkItemRepository.findById(savedWorkItem.getId()).orElseThrow();

        assertThat(foundWorkItem.getId()).isEqualTo(savedWorkItem.getId());
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundWorkItem, "application")).isFalse();
        assertThat(foundWorkItem.getApplication().getId()).isEqualTo(application.getId());
        assertThat(foundWorkItem.getType()).isEqualTo("interviewer assignment");
        assertThat(foundWorkItem.getStatus()).isEqualTo(HRWorkItemStatus.PENDING);
        assertThat(foundWorkItem.getCreatedAt()).isAfterOrEqualTo(beforeSave);
        assertThat(foundWorkItem.getUpdatedAt()).isEqualTo(foundWorkItem.getCreatedAt());
    }

    @Test
    void savesMultipleWorkItemsForOneApplication() {
        Application application = createApplication("WORK-002");

        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, "interviewer assignment"));
        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, "schedule confirmation"));
        hrWorkItemRepository.saveAndFlush(new HRWorkItem(application, "result notification"));
        entityManager.clear();

        assertThat(hrWorkItemRepository.findAll())
                .filteredOn(workItem -> workItem.getApplication().getId().equals(application.getId()))
                .hasSize(3)
                .extracting(HRWorkItem::getStatus)
                .containsOnly(HRWorkItemStatus.PENDING);
    }

    @Test
    void countsOnlyPendingWorkItemsForApplication() {
        Application application = createApplication("WORK-003");
        HRWorkItem pendingFirst = hrWorkItemRepository.saveAndFlush(
                new HRWorkItem(application, "interviewer assignment")
        );
        HRWorkItem pendingSecond = hrWorkItemRepository.saveAndFlush(
                new HRWorkItem(application, "schedule confirmation")
        );
        hrWorkItemRepository.saveAndFlush(
                new HRWorkItem(application, "result notification", HRWorkItemStatus.COMPLETED)
        );
        entityManager.clear();

        assertThat(hrWorkItemRepository.countByApplicationIdAndStatus(
                application.getId(),
                HRWorkItemStatus.PENDING
        )).isEqualTo(2);
        assertThat(hrWorkItemRepository.findById(pendingFirst.getId()).orElseThrow().getStatus())
                .isEqualTo(HRWorkItemStatus.PENDING);
        assertThat(hrWorkItemRepository.findById(pendingSecond.getId()).orElseThrow().getStatus())
                .isEqualTo(HRWorkItemStatus.PENDING);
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

}
