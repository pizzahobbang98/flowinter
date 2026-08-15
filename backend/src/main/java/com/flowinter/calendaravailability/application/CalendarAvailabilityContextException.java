package com.flowinter.calendaravailability.application;

public class CalendarAvailabilityContextException extends RuntimeException {

    private final CalendarAvailabilityErrorCode errorCode;

    public CalendarAvailabilityContextException(CalendarAvailabilityErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
    }

    public CalendarAvailabilityErrorCode getErrorCode() {
        return errorCode;
    }
}
