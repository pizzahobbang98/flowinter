package com.flowinter.calendaravailability.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CalendarAvailabilityResult(
        String status,
        String timezone,
        Integer durationMinutes,
        List<CalendarAvailabilitySlot> availableSlots
) {
}
