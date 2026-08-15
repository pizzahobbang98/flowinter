package com.flowinter.calendaravailability.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;
import java.util.List;

@ConfigurationProperties(prefix = "flowinter.calendar")
public record CalendarHolidayProperties(List<LocalDate> holidayDates) {
}
