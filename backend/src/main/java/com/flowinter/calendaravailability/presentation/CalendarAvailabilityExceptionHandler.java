package com.flowinter.calendaravailability.presentation;

import com.flowinter.calendaravailability.application.CalendarAvailabilityContextException;
import com.flowinter.calendaravailability.application.CalendarAvailabilityErrorCode;
import com.flowinter.calendaravailability.application.CalendarAvailabilityHermesException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = CalendarAvailabilityController.class)
public class CalendarAvailabilityExceptionHandler {

    @ExceptionHandler(CalendarAvailabilityContextException.class)
    ProblemDetail handleContextFailure(CalendarAvailabilityContextException exception) {
        return problem(
                contextStatus(exception.getErrorCode()),
                exception.getErrorCode().name(),
                contextMessage(exception.getErrorCode())
        );
    }

    @ExceptionHandler(CalendarAvailabilityHermesException.class)
    ProblemDetail handleHermesFailure(CalendarAvailabilityHermesException exception) {
        return problem(
                HttpStatus.BAD_GATEWAY,
                "CALENDAR_AVAILABILITY_UNAVAILABLE",
                "Calendar availability is temporarily unavailable."
        );
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, InvalidCalendarAvailabilityRequestException.class})
    ProblemDetail handleInvalidRequest(Exception exception) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "INVALID_CALENDAR_AVAILABILITY_REQUEST",
                "searchStart and searchEnd must be provided, and searchStart must be earlier than searchEnd."
        );
    }

    private HttpStatus contextStatus(CalendarAvailabilityErrorCode errorCode) {
        return switch (errorCode) {
            case APPLICATION_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_APPLICATION_STAGE, INTERVIEWER_NOT_ASSIGNED, CALENDAR_NOT_CONFIGURED -> HttpStatus.CONFLICT;
        };
    }

    private String contextMessage(CalendarAvailabilityErrorCode errorCode) {
        return switch (errorCode) {
            case APPLICATION_NOT_FOUND -> "Application was not found.";
            case INVALID_APPLICATION_STAGE -> "Application is not in the interview stage.";
            case INTERVIEWER_NOT_ASSIGNED -> "Interviewer is not assigned.";
            case CALENDAR_NOT_CONFIGURED -> "Interviewer calendar is not configured.";
        };
    }

    private ProblemDetail problem(HttpStatus status, String errorCode, String message) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, message);
        problemDetail.setProperty("errorCode", errorCode);
        problemDetail.setProperty("message", message);
        return problemDetail;
    }
}
