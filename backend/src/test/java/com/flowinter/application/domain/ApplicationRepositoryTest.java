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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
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
    void savesCandidateJobAndApplicationWithRelationshipsAndTimestamps() {
        Instant beforeSave = Instant.now();
        Job savedJob = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", "BE-001", JobStatus.OPEN)
        );
        Candidate savedCandidate = candidateRepository.saveAndFlush(
                new Candidate("김지원", "j.support@example.test")
        );
        Application application = new Application(savedCandidate, savedJob, "APP-TEST-REPOSITORY-001");

        Application savedApplication = applicationRepository.saveAndFlush(application);
        entityManager.clear();
        Application foundApplication = applicationRepository.findById(savedApplication.getId()).orElseThrow();

        assertThat(foundApplication.getId()).isEqualTo(savedApplication.getId());
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundApplication, "candidate")).isFalse();
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundApplication, "job")).isFalse();
        assertThat(foundApplication.getCandidate().getId()).isEqualTo(savedCandidate.getId());
        assertThat(foundApplication.getCandidate().getName()).isEqualTo("김지원");
        assertThat(foundApplication.getJob().getId()).isEqualTo(savedJob.getId());
        assertThat(foundApplication.getJob().getTitle()).isEqualTo("Backend Developer");
        assertThat(foundApplication.getApplicationCode()).isEqualTo("APP-TEST-REPOSITORY-001");
        assertThat(foundApplication.getCurrentStage()).isEqualTo(ApplicationStage.DOCUMENT_REVIEW);
        assertThat(foundApplication.getCurrentStageEnteredAt()).isAfterOrEqualTo(beforeSave);
        assertThat(foundApplication.getCreatedAt()).isAfterOrEqualTo(beforeSave);
        assertThat(foundApplication.getUpdatedAt()).isEqualTo(foundApplication.getCreatedAt());
    }

    @Test
    void findsApplicationsByApplicationCodeAndRejectsDuplicateCodes() {
        Application application = saveApplication("REPOSITORY-CODE-001", ApplicationStage.INTERVIEW);
        entityManager.clear();

        assertThat(applicationRepository.findByApplicationCode("APP-TEST-REPOSITORY-CODE-001"))
                .hasValueSatisfying(found -> {
                    assertThat(found.getId()).isEqualTo(application.getId());
                    assertThat(found.getCandidate().getName()).isEqualTo("Candidate REPOSITORY-CODE-001");
                    assertThat(found.getJob().getTitle()).isEqualTo("Job REPOSITORY-CODE-001");
                });

        Job duplicateJob = jobRepository.saveAndFlush(
                new Job("Duplicate", "Platform", "REPOSITORY-CODE-002", JobStatus.OPEN)
        );
        Candidate duplicateCandidate = candidateRepository.saveAndFlush(
                new Candidate("Duplicate", "duplicate@example.test")
        );

        assertThatThrownBy(() -> applicationRepository.saveAndFlush(new Application(
                duplicateCandidate,
                duplicateJob,
                "APP-TEST-REPOSITORY-CODE-001"
        ))).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void allowsHistoricalApplicationsAndFindsTheSingleActiveApplication() {
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("강재환", "jaehwan.kang@example.test")
        );
        Job previousJob = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", "BE-002", JobStatus.CLOSED)
        );
        Job currentJob = jobRepository.saveAndFlush(
                new Job("AI Agent Developer", "AI", "AI-001", JobStatus.OPEN)
        );
        Instant previousStageEnteredAt = Instant.parse("2026-07-01T00:00:00Z");

        applicationRepository.saveAndFlush(new Application(
                candidate,
                previousJob,
                "APP-TEST-BE-002",
                ApplicationStage.REJECTED,
                previousStageEnteredAt
        ));
        applicationRepository.saveAndFlush(new Application(candidate, currentJob, "APP-TEST-AI-001"));
        entityManager.clear();

        assertThat(applicationRepository.findAll())
                .filteredOn(application -> application.getCandidate().getId().equals(candidate.getId()))
                .hasSize(2)
                .extracting(Application::getCurrentStage)
                .containsExactlyInAnyOrder(ApplicationStage.REJECTED, ApplicationStage.DOCUMENT_REVIEW);
        assertThat(applicationRepository.existsByCandidateIdAndCurrentStageIn(
                candidate.getId(),
                ApplicationStage.activeStages()
        )).isTrue();
        assertThat(ApplicationStage.HIRED.isTerminal()).isTrue();
        assertThat(ApplicationStage.REJECTED.isTerminal()).isTrue();
        assertThat(ApplicationStage.INTERVIEW.isTerminal()).isFalse();
    }

    @Test
    void findsOnlyActiveApplicationsWithCandidateAndJobLoaded() {
        Application documentReview = saveApplication("REPOSITORY-001", ApplicationStage.DOCUMENT_REVIEW);
        Application interview = saveApplication("REPOSITORY-002", ApplicationStage.INTERVIEW);
        Application decision = saveApplication("REPOSITORY-003", ApplicationStage.DECISION);
        saveApplication("REPOSITORY-004", ApplicationStage.HIRED);
        saveApplication("REPOSITORY-005", ApplicationStage.REJECTED);
        entityManager.clear();

        List<Application> activeApplications = applicationRepository
                .findByCurrentStageInOrderByCreatedAtAscIdAsc(ApplicationStage.activeStages());

        assertThat(activeApplications)
                .extracting(Application::getId)
                .containsExactlyInAnyOrder(
                        documentReview.getId(),
                        interview.getId(),
                        decision.getId()
                );
        assertThat(activeApplications).allSatisfy(application -> {
            assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                    .isLoaded(application, "candidate")).isTrue();
            assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                    .isLoaded(application, "job")).isTrue();
        });
    }

    private Application saveApplication(String jobCode, ApplicationStage stage) {
        Job job = jobRepository.saveAndFlush(
                new Job("Job " + jobCode, "Platform", jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Candidate " + jobCode, jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(new Application(
                candidate,
                job,
                "APP-TEST-" + jobCode,
                stage,
                Instant.parse("2026-08-12T00:00:00Z")
        ));
    }
}
