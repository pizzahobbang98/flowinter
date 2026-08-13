package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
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
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(InterviewerAssignmentService.class)
class InterviewerAssignmentServiceTest {

    @Autowired
    private InterviewerAssignmentService interviewerAssignmentService;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Test
    void returnsFalseWhenApplicationHasNoAssignments() {
        Application application = createApplication("ASSIGNMENT-SERVICE-001");

        assertThat(interviewerAssignmentService.isAssigned(application.getId())).isFalse();
    }

    @Test
    void returnsTrueWhenApplicationHasOneAssignment() {
        Application application = createApplication("ASSIGNMENT-SERVICE-002");
        saveAssignment(application, "interviewer-001@example.test");

        assertThat(interviewerAssignmentService.isAssigned(application.getId())).isTrue();
    }

    @Test
    void returnsTrueWhenApplicationHasMultipleAssignments() {
        Application application = createApplication("ASSIGNMENT-SERVICE-003");
        saveAssignment(application, "interviewer-001@example.test");
        saveAssignment(application, "interviewer-002@example.test");

        assertThat(interviewerAssignmentService.isAssigned(application.getId())).isTrue();
    }

    @Test
    void checksAssignmentsForRequestedApplicationOnly() {
        Application applicationWithAssignment = createApplication("ASSIGNMENT-SERVICE-004");
        Application applicationWithoutAssignment = createApplication("ASSIGNMENT-SERVICE-005");
        saveAssignment(applicationWithAssignment, "interviewer-003@example.test");

        assertThat(interviewerAssignmentService.isAssigned(applicationWithAssignment.getId())).isTrue();
        assertThat(interviewerAssignmentService.isAssigned(applicationWithoutAssignment.getId())).isFalse();
    }

    @Test
    void rejectsMissingApplication() {
        assertThatThrownBy(() -> interviewerAssignmentService.isAssigned(UUID.randomUUID()))
                .isInstanceOf(ApplicationNotFoundException.class);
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

    private void saveAssignment(Application application, String email) {
        InterviewerProfile interviewer = interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                "Interviewer", email, "Platform", "Backend Engineer", true
        ));
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, interviewer));
    }
}
