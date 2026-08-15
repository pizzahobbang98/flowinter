package com.flowinter.calendaravailability.application;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(CalendarAvailabilityContextService.class)
class CalendarAvailabilityContextServiceTest {

    @Autowired
    private CalendarAvailabilityContextService calendarAvailabilityContextService;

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
    void returnsCalendarIdsForInterviewApplicationWithConfiguredInterviewers() {
        Application application = createApplication("CALENDAR-CONTEXT-001", ApplicationStage.INTERVIEW);
        assignInterviewer(application, "first@example.test", "first-calendar-id");
        assignInterviewer(application, "second@example.test", "second-calendar-id");

        CalendarAvailabilityContext context = calendarAvailabilityContextService.build(application.getApplicationCode());

        assertThat(context.applicationCode()).isEqualTo(application.getApplicationCode());
        assertThat(context.calendarIds()).containsExactly("first-calendar-id", "second-calendar-id");
    }

    @Test
    void rejectsMissingApplication() {
        assertFailure("APP-TEST-MISSING", CalendarAvailabilityErrorCode.APPLICATION_NOT_FOUND);
    }

    @Test
    void rejectsApplicationOutsideInterviewStage() {
        Application application = createApplication("CALENDAR-CONTEXT-002", ApplicationStage.DOCUMENT_REVIEW);
        assignInterviewer(application, "interviewer@example.test", "configured-calendar-id");

        assertFailure(application.getApplicationCode(), CalendarAvailabilityErrorCode.INVALID_APPLICATION_STAGE);
    }

    @Test
    void rejectsApplicationWithoutAssignedInterviewers() {
        Application application = createApplication("CALENDAR-CONTEXT-003", ApplicationStage.INTERVIEW);

        assertFailure(application.getApplicationCode(), CalendarAvailabilityErrorCode.INTERVIEWER_NOT_ASSIGNED);
    }

    @Test
    void rejectsAssignedInterviewerWithoutCalendarConfiguration() {
        Application application = createApplication("CALENDAR-CONTEXT-004", ApplicationStage.INTERVIEW);
        assignInterviewer(application, "interviewer@example.test", null);

        assertFailure(application.getApplicationCode(), CalendarAvailabilityErrorCode.CALENDAR_NOT_CONFIGURED);
    }

    @Test
    void rejectsAllCalendarIdsWhenOneOfTwoInterviewersIsNotConfigured() {
        Application application = createApplication("CALENDAR-CONTEXT-005", ApplicationStage.INTERVIEW);
        assignInterviewer(application, "configured@example.test", "configured-calendar-id");
        assignInterviewer(application, "not-configured@example.test", " ");

        assertFailure(application.getApplicationCode(), CalendarAvailabilityErrorCode.CALENDAR_NOT_CONFIGURED);
    }

    private Application createApplication(String suffix, ApplicationStage stage) {
        Job job = jobRepository.saveAndFlush(new Job("Backend Developer", "Platform", suffix, JobStatus.OPEN));
        Candidate candidate = candidateRepository.saveAndFlush(
                new Candidate("Calendar Context Candidate", suffix.toLowerCase() + "@example.test")
        );
        return applicationRepository.saveAndFlush(
                new Application(candidate, job, "APP-TEST-" + suffix, stage, Instant.now())
        );
    }

    private void assignInterviewer(Application application, String email, String calendarId) {
        InterviewerProfile interviewer = new InterviewerProfile(
                "Interviewer", email, "Platform", "Backend Engineer", true
        );
        interviewer.configureGoogleCalendar(calendarId);
        interviewerProfileRepository.saveAndFlush(interviewer);
        interviewerAssignmentRepository.saveAndFlush(new InterviewerAssignment(application, interviewer));
    }

    private void assertFailure(String applicationCode, CalendarAvailabilityErrorCode expectedErrorCode) {
        assertThatThrownBy(() -> calendarAvailabilityContextService.build(applicationCode))
                .isInstanceOfSatisfying(CalendarAvailabilityContextException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(expectedErrorCode)
                );
    }
}
