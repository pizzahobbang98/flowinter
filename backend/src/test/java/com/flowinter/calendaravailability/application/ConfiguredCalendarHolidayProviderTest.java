package com.flowinter.calendaravailability.application;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfiguredCalendarHolidayProviderTest {

    @Test
    void returnsOnlyConfiguredHolidaysWithinInclusiveSearchRange() {
        CalendarHolidayProvider provider = new ConfiguredCalendarHolidayProvider(new CalendarHolidayProperties(List.of(
                LocalDate.parse("2026-08-16"),
                LocalDate.parse("2026-08-17"),
                LocalDate.parse("2026-08-19"),
                LocalDate.parse("2026-08-21"),
                LocalDate.parse("2026-10-05")
        )));

        assertThat(provider.getHolidayDates(
                LocalDate.parse("2026-08-17"), LocalDate.parse("2026-08-21")
        )).containsExactly(
                LocalDate.parse("2026-08-17"),
                LocalDate.parse("2026-08-19"),
                LocalDate.parse("2026-08-21")
        );
    }

    @Test
    void returnsEmptyListWhenHolidayConfigurationIsEmpty() {
        CalendarHolidayProvider provider = new ConfiguredCalendarHolidayProvider(
                new CalendarHolidayProperties(List.of())
        );

        assertThat(provider.getHolidayDates(
                LocalDate.parse("2026-08-17"), LocalDate.parse("2026-08-21")
        )).isEmpty();
    }
}
