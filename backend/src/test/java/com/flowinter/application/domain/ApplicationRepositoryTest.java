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

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ApplicationRepositoryTest {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsApplicationInPostgreSql() {
        Job savedJob = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", "BE-001", JobStatus.OPEN)
        );
        Candidate savedCandidate = candidateRepository.saveAndFlush(
                new Candidate("김지원", "j.support@example.test")
        );
        Application application = new Application(savedCandidate, savedJob);

        Application savedApplication = applicationRepository.saveAndFlush(application);
        entityManager.clear();
        Application foundApplication = applicationRepository.findById(savedApplication.getId()).orElseThrow();

        assertThat(foundApplication.getId()).isEqualTo(savedApplication.getId());
        assertThat(foundApplication.getCandidate().getId()).isEqualTo(savedCandidate.getId());
        assertThat(foundApplication.getJob().getId()).isEqualTo(savedJob.getId());
        assertThat(foundApplication.getCurrentStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
        assertThat(foundApplication.getCurrentStageEnteredAt()).isNotNull();
        assertThat(foundApplication.getCreatedAt()).isNotNull();
        assertThat(foundApplication.getUpdatedAt()).isNotNull();
    }
}
