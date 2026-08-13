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
    private InterviewerProfileRepository interviewerProfileRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAssignmentWithLazyApplicationRelationshipAndTimestamps() {
        Instant beforeSave = Instant.now();
        Application application = createApplication("ASSIGNMENT-001");

        InterviewerAssignment savedAssignment = interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(application, createInterviewer("interviewer-001@example.test"))
        );
        entityManager.clear();
        InterviewerAssignment foundAssignment = interviewerAssignmentRepository
                .findById(savedAssignment.getId())
                .orElseThrow();

        assertThat(foundAssignment.getId()).isEqualTo(savedAssignment.getId());
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundAssignment, "application")).isFalse();
        assertThat(foundAssignment.getApplication().getId()).isEqualTo(application.getId());
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(foundAssignment, "interviewerProfile")).isFalse();
        assertThat(foundAssignment.getInterviewerProfile().getEmail()).isEqualTo("interviewer-001@example.test");
        assertThat(foundAssignment.getCreatedAt()).isAfterOrEqualTo(beforeSave);
        assertThat(foundAssignment.getUpdatedAt()).isEqualTo(foundAssignment.getCreatedAt());
    }

    @Test
    void savesMultipleAssignmentsForOneApplication() {
        Application application = createApplication("ASSIGNMENT-002");

        InterviewerProfile first = createInterviewer("interviewer-001@example.test");
        InterviewerProfile second = createInterviewer("interviewer-002@example.test");
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, first));
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, second));
        entityManager.clear();

        assertThat(interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(application.getId()))
                .hasSize(2)
                .extracting(assignment -> assignment.getInterviewerProfile().getId())
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(interviewerAssignmentRepository.existsByApplicationIdAndInterviewerProfileId(
                application.getId(), first.getId()
        )).isTrue();
        assertThat(interviewerAssignmentRepository.existsByApplicationIdAndInterviewerProfileId(
                application.getId(), java.util.UUID.randomUUID()
        )).isFalse();
    }

    @Test
    void checksAssignmentExistenceByApplication() {
        Application applicationWithAssignment = createApplication("ASSIGNMENT-003");
        Application applicationWithoutAssignment = createApplication("ASSIGNMENT-004");
        interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(applicationWithAssignment, createInterviewer("interviewer-003@example.test"))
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
        return applicationRepository.saveAndFlush(new Application(candidate, job, "APP-TEST-" + jobCode));
    }

    private InterviewerProfile createInterviewer(String email) {
        return interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                "Interviewer", email, "Platform", "Backend Engineer", true
        ));
    }
}
