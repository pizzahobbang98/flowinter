package com.flowinter.calendaravailability.application;

import java.time.LocalDate;
import java.util.List;

public interface CalendarHolidayProvider {

    List<LocalDate> getHolidayDates(LocalDate startDate, LocalDate endDate);
}
