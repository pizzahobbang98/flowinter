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
@Import(ApplicationInterviewerQueryService.class)
class ApplicationInterviewerQueryServiceTest {

    @Autowired
    private ApplicationInterviewerQueryService applicationInterviewerQueryService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Test
    void returnsConfirmedInterviewerProfilesForAnApplication() {
        Application application = createApplication("CONFIRMED-INTERVIEWERS-001");
        InterviewerProfile lead = createInterviewer(
                "김도현", "kim.dohyun@example.test", "Backend Lead"
        );
        InterviewerProfile senior = createInterviewer(
                "박준영", "park.junyoung@example.test", "Senior Backend Engineer"
        );
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, lead));
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, senior));

        ApplicationInterviewersResponse response = applicationInterviewerQueryService
                .findInterviewers(application.getId());

        assertThat(response.applicationId()).isEqualTo(application.getId());
        assertThat(response.interviewers()).hasSize(2);
        assertThat(response.interviewers())
                .extracting(ApplicationInterviewer::id)
                .containsExactlyInAnyOrder(lead.getId(), senior.getId());
        assertThat(response.interviewers())
                .extracting(
                        ApplicationInterviewer::name,
                        ApplicationInterviewer::email,
                        ApplicationInterviewer::departmentName,
                        ApplicationInterviewer::roleTitle
                )
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(
                                "김도현", "kim.dohyun@example.test", "Platform", "Backend Lead"
                        ),
                        org.assertj.core.groups.Tuple.tuple(
                                "박준영", "park.junyoung@example.test", "Platform", "Senior Backend Engineer"
                        )
                );
    }

    @Test
    void returnsAnEmptyListWhenNoInterviewerIsAssigned() {
        Application application = createApplication("CONFIRMED-INTERVIEWERS-002");

        assertThat(applicationInterviewerQueryService.findInterviewers(application.getId()).interviewers())
                .isEmpty();
    }

    @Test
    void rejectsAnUnknownApplication() {
        assertThatThrownBy(() -> applicationInterviewerQueryService.findInterviewers(UUID.randomUUID()))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    private Application createApplication(String jobCode) {
        Job job = jobRepository.saveAndFlush(
                new Job("Backend Developer", "Platform", jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Candidate", jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(new Application(candidate, job, "APP-TEST-" + jobCode));
    }

    private InterviewerProfile createInterviewer(String name, String email, String roleTitle) {
        return interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                name, email, "Platform", roleTitle, true
        ));
    }
}
