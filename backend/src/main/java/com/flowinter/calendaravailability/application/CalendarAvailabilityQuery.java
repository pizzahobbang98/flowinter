package com.flowinter.calendaravailability.application;

import java.time.OffsetDateTime;

public record CalendarAvailabilityQuery(
        OffsetDateTime searchStart,
        OffsetDateTime searchEnd,
        Integer durationMinutes,
        String timezone,
        Integer slotIntervalMinutes
) {
}
