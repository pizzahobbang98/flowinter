package com.flowinter.calendaravailability.application;

import org.springframework.stereotype.Service;

@Service
public class CalendarAvailabilityService {

    private final CalendarAvailabilityContextService calendarAvailabilityContextService;
    private final CalendarAvailabilityHermesService calendarAvailabilityHermesService;
    private final CalendarHolidayProvider calendarHolidayProvider;

    public CalendarAvailabilityService(
            CalendarAvailabilityContextService calendarAvailabilityContextService,
            CalendarAvailabilityHermesService calendarAvailabilityHermesService,
            CalendarHolidayProvider calendarHolidayProvider
    ) {
        this.calendarAvailabilityContextService = calendarAvailabilityContextService;
        this.calendarAvailabilityHermesService = calendarAvailabilityHermesService;
        this.calendarHolidayProvider = calendarHolidayProvider;
    }

    public CalendarAvailabilityResult findAvailability(
            String applicationCode,
            CalendarAvailabilityQuery query
    ) {
        CalendarAvailabilityContext context = calendarAvailabilityContextService.build(applicationCode);
        var holidayDates = calendarHolidayProvider.getHolidayDates(
                query.searchStart().toLocalDate(),
                query.searchEnd().toLocalDate()
        );

        return calendarAvailabilityHermesService.requestAvailability(new CalendarAvailabilityHermesRequest(
                context.calendarIds(),
                query.searchStart(),
                query.searchEnd(),
                query.durationMinutes(),
                query.timezone(),
                query.slotIntervalMinutes(),
                holidayDates
        ));
    }
}
