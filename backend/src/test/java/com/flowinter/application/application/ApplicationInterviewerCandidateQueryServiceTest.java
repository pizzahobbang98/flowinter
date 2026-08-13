package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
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

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({
        InterviewerAssignmentService.class,
        ApplicationInterviewerCandidateQueryService.class
})
class ApplicationInterviewerCandidateQueryServiceTest {

    @Autowired
    private ApplicationInterviewerCandidateQueryService applicationInterviewerCandidateQueryService;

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
    void returnsOnlyEligibleInterviewersFromTheApplicationsTeam() {
        Application application = createApplication(
                "INTERVIEWER-CANDIDATE-001",
                "Platform",
                ApplicationStage.INTERVIEW
        );
        InterviewerProfile eligible = saveInterviewer(
                "김도현",
                "kim.dohyun@example.test",
                "Platform",
                "Backend Lead",
                true
        );
        saveInterviewer(
                "제외대상",
                "excluded@example.test",
                "Platform",
                "Backend Engineer",
                false
        );
        saveInterviewer(
                "다른팀",
                "other-team@example.test",
                "Product",
                "Product Lead",
                true
        );

        ApplicationInterviewerCandidatesResponse response = applicationInterviewerCandidateQueryService
                .findCandidates(application.getId());

        assertThat(response.team().name()).isEqualTo("Platform");
        assertThat(response.interviewers())
                .extracting(InterviewerCandidate::id)
                .containsExactly(eligible.getId());
        assertThat(response.interviewers().getFirst())
                .extracting(
                        InterviewerCandidate::name,
                        InterviewerCandidate::email,
                        InterviewerCandidate::roleTitle
                )
                .containsExactly("김도현", "kim.dohyun@example.test", "Backend Lead");
    }

    @Test
    void returnsNoCandidatesWhenTheApplicationIsNotInInterview() {
        Application application = createApplication(
                "INTERVIEWER-CANDIDATE-002",
                "Platform",
                ApplicationStage.DOCUMENT_REVIEW
        );
        saveInterviewer(
                "김도현",
                "non-interview@example.test",
                "Platform",
                "Backend Lead",
                true
        );

        ApplicationInterviewerCandidatesResponse response = applicationInterviewerCandidateQueryService
                .findCandidates(application.getId());

        assertThat(response.team().name()).isEqualTo("Platform");
        assertThat(response.interviewers()).isEmpty();
    }

    @Test
    void returnsNoCandidatesWhenAnInterviewerIsAlreadyAssigned() {
        Application application = createApplication(
                "INTERVIEWER-CANDIDATE-003",
                "Platform",
                ApplicationStage.INTERVIEW
        );
        saveInterviewer(
                "김도현",
                "assigned@example.test",
                "Platform",
                "Backend Lead",
                true
        );
        interviewerAssignmentRepository.saveAndFlush(
                new InterviewerAssignment(application, "interviewer-001")
        );

        ApplicationInterviewerCandidatesResponse response = applicationInterviewerCandidateQueryService
                .findCandidates(application.getId());

        assertThat(response.interviewers()).isEmpty();
    }

    @Test
    void returnsAnEmptyListWhenNoEligibleInterviewerExistsForTheTeam() {
        Application application = createApplication(
                "INTERVIEWER-CANDIDATE-004",
                "Design",
                ApplicationStage.INTERVIEW
        );

        ApplicationInterviewerCandidatesResponse response = applicationInterviewerCandidateQueryService
                .findCandidates(application.getId());

        assertThat(response.team().name()).isEqualTo("Design");
        assertThat(response.interviewers()).isEmpty();
    }

    @Test
    void rejectsAnUnknownApplication() {
        assertThatThrownBy(() -> applicationInterviewerCandidateQueryService.findCandidates(
                UUID.randomUUID()
        )).isInstanceOf(ApplicationNotFoundException.class);
    }

    private Application createApplication(
            String jobCode,
            String departmentName,
            ApplicationStage currentStage
    ) {
        Job job = jobRepository.saveAndFlush(
                new Job("Backend Developer", departmentName, jobCode, JobStatus.OPEN)
        );
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Interviewer Candidate", jobCode.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(new Application(
                candidate,
                job,
                currentStage,
                Instant.parse("2026-08-13T00:00:00Z")
        ));
    }

    private InterviewerProfile saveInterviewer(
            String name,
            String email,
            String departmentName,
            String roleTitle,
            boolean interviewerEligible
    ) {
        return interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                name,
                email,
                departmentName,
                roleTitle,
                interviewerEligible
        ));
    }
}
