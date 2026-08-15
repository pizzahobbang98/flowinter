package com.flowinter.calendaravailability.application;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@EnableConfigurationProperties(CalendarHolidayProperties.class)
public class ConfiguredCalendarHolidayProvider implements CalendarHolidayProvider {

    private final CalendarHolidayProperties properties;

    public ConfiguredCalendarHolidayProvider(CalendarHolidayProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<LocalDate> getHolidayDates(LocalDate startDate, LocalDate endDate) {
        if (properties.holidayDates() == null) {
            return List.of();
        }

        return properties.holidayDates().stream()
                .filter(holidayDate -> !holidayDate.isBefore(startDate) && !holidayDate.isAfter(endDate))
                .toList();
    }
}
