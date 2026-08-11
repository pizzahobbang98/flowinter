package com.flowinter.job.domain;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JobRepositoryTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsJobInPostgreSql() {
        Job job = new Job("Backend Developer", "Platform", "BE-001", JobStatus.OPEN);

        Job savedJob = jobRepository.saveAndFlush(job);
        entityManager.clear();
        Job foundJob = jobRepository.findById(savedJob.getId()).orElseThrow();

        assertThat(foundJob.getId()).isEqualTo(savedJob.getId());
        assertThat(foundJob.getTitle()).isEqualTo("Backend Developer");
        assertThat(foundJob.getDepartmentName()).isEqualTo("Platform");
        assertThat(foundJob.getJobCode()).isEqualTo("BE-001");
        assertThat(foundJob.getStatus()).isEqualTo(JobStatus.OPEN);
        assertThat(foundJob.getCreatedAt()).isNotNull();
        assertThat(foundJob.getUpdatedAt()).isNotNull();
    }
}
