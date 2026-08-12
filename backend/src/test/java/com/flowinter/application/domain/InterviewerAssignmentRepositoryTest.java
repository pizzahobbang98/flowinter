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
class InterviewerAssignmentRepositoryTest {

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAssignmentWithLazyApplicationRelationshipAndTimestamps() {
        Instant beforeSave = Instant.now();
        Application application = createApplication("ASSIGNMENT-001");

        InterviewerAssignment savedAssignment = interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(application, "interviewer-001")
        );
        entityManager.clear();
        InterviewerAssignment foundAssignment = interviewerAssignmentRepository
                .findById(savedAssignment.getId())
                .orElseThrow();

        assertThat(foundAssignment.getId()).isEqualTo(savedAssignment.getId());
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundAssignment, "application")).isFalse();
        assertThat(foundAssignment.getApplication().getId()).isEqualTo(application.getId());
        assertThat(foundAssignment.getInterviewerReference()).isEqualTo("interviewer-001");
        assertThat(foundAssignment.getCreatedAt()).isAfterOrEqualTo(beforeSave);
        assertThat(foundAssignment.getUpdatedAt()).isEqualTo(foundAssignment.getCreatedAt());
    }

    @Test
    void savesMultipleAssignmentsForOneApplication() {
        Application application = createApplication("ASSIGNMENT-002");

        interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(application, "interviewer-001")
        );
        interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(application, "interviewer-002")
        );
        entityManager.clear();

        assertThat(interviewerAssignmentRepository.findAll())
                .filteredOn(assignment -> assignment.getApplication().getId().equals(application.getId()))
                .hasSize(2)
                .extracting(InterviewerAssignment::getInterviewerReference)
                .containsExactlyInAnyOrder("interviewer-001", "interviewer-002");
    }

    @Test
    void checksAssignmentExistenceByApplication() {
        Application applicationWithAssignment = createApplication("ASSIGNMENT-003");
        Application applicationWithoutAssignment = createApplication("ASSIGNMENT-004");
        interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(applicationWithAssignment, "interviewer-001")
        );

        assertThat(interviewerAssignmentRepository.existsByApplicationId(
                applicationWithAssignment.getId()
        )).isTrue();
        assertThat(interviewerAssignmentRepository.existsByApplicationId(
                applicationWithoutAssignment.getId()
        )).isFalse();
    }

    private Application createApplication(String jobCode) {
        Job job = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Interviewer Assignment Candidate", jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(new Application(candidate, job));
    }
}
