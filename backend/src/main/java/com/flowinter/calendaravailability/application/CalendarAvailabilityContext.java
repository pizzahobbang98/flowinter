package com.flowinter.calendaravailability.application;

import java.util.List;

public record CalendarAvailabilityContext(
        String applicationCode,
        List<String> calendarIds
) {
}
