package com.flowinter.calendaravailability.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CalendarAvailabilityContextService {

    private final ApplicationRepository applicationRepository;
    private final InterviewerAssignmentRepository interviewerAssignmentRepository;

    public CalendarAvailabilityContextService(
            ApplicationRepository applicationRepository,
            InterviewerAssignmentRepository interviewerAssignmentRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.interviewerAssignmentRepository = interviewerAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public CalendarAvailabilityContext build(String applicationCode) {
        Application application = applicationRepository.findByApplicationCode(applicationCode)
                .orElseThrow(() -> new CalendarAvailabilityContextException(
                        CalendarAvailabilityErrorCode.APPLICATION_NOT_FOUND
                ));

        if (application.getCurrentStage() != ApplicationStage.INTERVIEW) {
            throw new CalendarAvailabilityContextException(
                    CalendarAvailabilityErrorCode.INVALID_APPLICATION_STAGE
            );
        }

        List<String> calendarIds = interviewerAssignmentRepository
                .findByApplicationIdOrderByCreatedAtAscIdAsc(application.getId())
                .stream()
                .map(assignment -> assignment.getInterviewerProfile().getGoogleCalendarId())
                .toList();

        if (calendarIds.isEmpty()) {
            throw new CalendarAvailabilityContextException(
                    CalendarAvailabilityErrorCode.INTERVIEWER_NOT_ASSIGNED
            );
        }
        if (calendarIds.stream().anyMatch(calendarId -> calendarId == null || calendarId.isBlank())) {
            throw new CalendarAvailabilityContextException(
                    CalendarAvailabilityErrorCode.CALENDAR_NOT_CONFIGURED
            );
        }

        return new CalendarAvailabilityContext(application.getApplicationCode(), calendarIds);
    }
}
