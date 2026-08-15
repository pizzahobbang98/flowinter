package com.flowinter.calendaravailability.application;

import java.time.OffsetDateTime;

public record CalendarAvailabilitySlot(
        OffsetDateTime start,
        OffsetDateTime end
) {
}
