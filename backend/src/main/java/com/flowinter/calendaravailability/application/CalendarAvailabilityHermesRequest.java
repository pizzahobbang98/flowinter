package com.flowinter.calendaravailability.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record CalendarAvailabilityHermesRequest(
        List<String> calendarIds,
        OffsetDateTime searchStart,
        OffsetDateTime searchEnd,
        Integer durationMinutes,
        String timezone,
        Integer slotIntervalMinutes,
        List<LocalDate> holidayDates
) {
}
