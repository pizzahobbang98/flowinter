package com.flowinter.calendaravailability.presentation;

import com.flowinter.calendaravailability.application.CalendarAvailabilityQuery;
import com.flowinter.calendaravailability.application.CalendarAvailabilityResult;
import com.flowinter.calendaravailability.application.CalendarAvailabilityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications/by-code")
public class CalendarAvailabilityController {

    private static final int DURATION_MINUTES = 60;
    private static final String TIMEZONE = "Asia/Seoul";
    private static final int SLOT_INTERVAL_MINUTES = 30;

    private final CalendarAvailabilityService calendarAvailabilityService;

    public CalendarAvailabilityController(CalendarAvailabilityService calendarAvailabilityService) {
        this.calendarAvailabilityService = calendarAvailabilityService;
    }

    @PostMapping("/{applicationCode}/calendar-availability")
    public CalendarAvailabilityResult findAvailability(
            @PathVariable String applicationCode,
            @Valid @RequestBody CalendarAvailabilityRequest request
    ) {
        if (!request.searchStart().isBefore(request.searchEnd())) {
            throw new InvalidCalendarAvailabilityRequestException(
                    "searchStart must be earlier than searchEnd"
            );
        }

        return calendarAvailabilityService.findAvailability(applicationCode, new CalendarAvailabilityQuery(
                request.searchStart(),
                request.searchEnd(),
                DURATION_MINUTES,
                TIMEZONE,
                SLOT_INTERVAL_MINUTES
        ));
    }
}
