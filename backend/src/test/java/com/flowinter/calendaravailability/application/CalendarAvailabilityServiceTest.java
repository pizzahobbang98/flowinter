package com.flowinter.calendaravailability.application;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalendarAvailabilityServiceTest {

    private final CalendarAvailabilityContextService calendarAvailabilityContextService = mock(
            CalendarAvailabilityContextService.class
    );
    private final CalendarAvailabilityHermesService calendarAvailabilityHermesService = mock(
            CalendarAvailabilityHermesService.class
    );
    private final CalendarHolidayProvider calendarHolidayProvider = mock(CalendarHolidayProvider.class);
    private final CalendarAvailabilityService calendarAvailabilityService = new CalendarAvailabilityService(
            calendarAvailabilityContextService,
            calendarAvailabilityHermesService,
            calendarHolidayProvider
    );

    @Test
    void buildsHermesRequestFromContextCalendarIdsAndQuery() {
        String applicationCode = "APP-TEST-001";
        CalendarAvailabilityContext context = new CalendarAvailabilityContext(
                applicationCode, List.of("calendar-a", "calendar-b")
        );
        when(calendarAvailabilityContextService.build(applicationCode)).thenReturn(context);
        when(calendarHolidayProvider.getHolidayDates(
                query().searchStart().toLocalDate(), query().searchEnd().toLocalDate()
        )).thenReturn(List.of(LocalDate.parse("2026-08-17")));
        when(calendarAvailabilityHermesService.requestAvailability(org.mockito.ArgumentMatchers.any()))
                .thenReturn(result());

        calendarAvailabilityService.findAvailability(applicationCode, query());

        ArgumentCaptor<CalendarAvailabilityHermesRequest> request = ArgumentCaptor.forClass(
                CalendarAvailabilityHermesRequest.class
        );
        verify(calendarAvailabilityHermesService).requestAvailability(request.capture());
        assertThat(request.getValue()).isEqualTo(new CalendarAvailabilityHermesRequest(
                context.calendarIds(),
                query().searchStart(),
                query().searchEnd(),
                query().durationMinutes(),
                query().timezone(),
                query().slotIntervalMinutes(),
                List.of(LocalDate.parse("2026-08-17"))
        ));
    }

    @Test
    void returnsHermesResultWithoutChangingAvailableSlots() {
        String applicationCode = "APP-TEST-002";
        when(calendarAvailabilityContextService.build(applicationCode)).thenReturn(
                new CalendarAvailabilityContext(applicationCode, List.of("calendar-a", "calendar-b"))
        );
        when(calendarHolidayProvider.getHolidayDates(
                query().searchStart().toLocalDate(), query().searchEnd().toLocalDate()
        )).thenReturn(List.of());
        CalendarAvailabilityResult hermesResult = result();
        when(calendarAvailabilityHermesService.requestAvailability(org.mockito.ArgumentMatchers.any()))
                .thenReturn(hermesResult);

        CalendarAvailabilityResult result = calendarAvailabilityService.findAvailability(applicationCode, query());

        assertThat(result).isSameAs(hermesResult);
        assertThat(result.availableSlots()).extracting(CalendarAvailabilitySlot::start)
                .containsExactly(
                        OffsetDateTime.parse("2026-08-20T13:00:00+09:00"),
                        OffsetDateTime.parse("2026-08-20T09:00:00+09:00")
                );
    }

    @Test
    void propagatesContextFailureWithoutCallingHermes() {
        String applicationCode = "APP-TEST-003";
        CalendarAvailabilityContextException contextException = new CalendarAvailabilityContextException(
                CalendarAvailabilityErrorCode.CALENDAR_NOT_CONFIGURED
        );
        when(calendarAvailabilityContextService.build(applicationCode)).thenThrow(contextException);

        assertThatThrownBy(() -> calendarAvailabilityService.findAvailability(applicationCode, query()))
                .isSameAs(contextException);

        verify(calendarAvailabilityHermesService, never()).requestAvailability(
                org.mockito.ArgumentMatchers.any()
        );
        verify(calendarHolidayProvider, never()).getHolidayDates(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void propagatesHermesFailureWithoutReturningFallbackResult() {
        String applicationCode = "APP-TEST-004";
        when(calendarAvailabilityContextService.build(applicationCode)).thenReturn(
                new CalendarAvailabilityContext(applicationCode, List.of("calendar-a"))
        );
        when(calendarHolidayProvider.getHolidayDates(
                query().searchStart().toLocalDate(), query().searchEnd().toLocalDate()
        )).thenReturn(List.of());
        CalendarAvailabilityHermesException hermesException = new CalendarAvailabilityHermesException(
                "Hermes calendar availability response was blank"
        );
        when(calendarAvailabilityHermesService.requestAvailability(org.mockito.ArgumentMatchers.any()))
                .thenThrow(hermesException);

        assertThatThrownBy(() -> calendarAvailabilityService.findAvailability(applicationCode, query()))
                .isSameAs(hermesException);
    }

    @Test
    void queryDoesNotExposeCalendarIdsOrHolidayDates() {
        assertThat(Arrays.stream(CalendarAvailabilityQuery.class.getRecordComponents())
                .map(RecordComponent::getName))
                .doesNotContain("calendarIds", "holidayDates");
    }

    private CalendarAvailabilityQuery query() {
        return new CalendarAvailabilityQuery(
                OffsetDateTime.parse("2026-08-20T09:00:00+09:00"),
                OffsetDateTime.parse("2026-08-20T18:00:00+09:00"),
                60,
                "Asia/Seoul",
                30
        );
    }

    private CalendarAvailabilityResult result() {
        return new CalendarAvailabilityResult(
                "COMPLETED",
                "Asia/Seoul",
                60,
                List.of(
                        new CalendarAvailabilitySlot(
                                OffsetDateTime.parse("2026-08-20T13:00:00+09:00"),
                                OffsetDateTime.parse("2026-08-20T14:00:00+09:00")
                        ),
                        new CalendarAvailabilitySlot(
                                OffsetDateTime.parse("2026-08-20T09:00:00+09:00"),
                                OffsetDateTime.parse("2026-08-20T10:00:00+09:00")
                        )
                )
        );
    }
}
