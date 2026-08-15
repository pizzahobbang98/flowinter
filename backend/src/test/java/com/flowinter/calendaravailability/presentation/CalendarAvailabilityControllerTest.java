package com.flowinter.calendaravailability.presentation;

import com.flowinter.calendaravailability.application.CalendarAvailabilityContextException;
import com.flowinter.calendaravailability.application.CalendarAvailabilityErrorCode;
import com.flowinter.calendaravailability.application.CalendarAvailabilityHermesException;
import com.flowinter.calendaravailability.application.CalendarAvailabilityQuery;
import com.flowinter.calendaravailability.application.CalendarAvailabilityResult;
import com.flowinter.calendaravailability.application.CalendarAvailabilityService;
import com.flowinter.calendaravailability.application.CalendarAvailabilitySlot;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.RecordComponent;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CalendarAvailabilityController.class)
@Import(CalendarAvailabilityExceptionHandler.class)
class CalendarAvailabilityControllerTest {

    private static final String ENDPOINT = "/api/applications/by-code/{applicationCode}/calendar-availability";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CalendarAvailabilityService calendarAvailabilityService;

    @Test
    void returnsStructuredCalendarAvailabilityResult() throws Exception {
        when(calendarAvailabilityService.findAvailability(org.mockito.ArgumentMatchers.eq("APP-TEST-001"),
                org.mockito.ArgumentMatchers.any())).thenReturn(resultWithSlots());

        mockMvc.perform(post(ENDPOINT, "APP-TEST-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.timezone").value("Asia/Seoul"))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andExpect(jsonPath("$.availableSlots[0].start").value("2026-08-18T09:00:00+09:00"))
                .andExpect(jsonPath("$.availableSlots[0].end").value("2026-08-18T10:00:00+09:00"));

        ArgumentCaptor<CalendarAvailabilityQuery> query = ArgumentCaptor.forClass(CalendarAvailabilityQuery.class);
        verify(calendarAvailabilityService).findAvailability(org.mockito.ArgumentMatchers.eq("APP-TEST-001"), query.capture());
        assertThat(query.getValue()).isEqualTo(new CalendarAvailabilityQuery(
                OffsetDateTime.parse("2026-08-17T09:00:00+09:00"),
                OffsetDateTime.parse("2026-08-21T18:00:00+09:00"),
                60,
                "Asia/Seoul",
                30
        ));
    }

    @Test
    void returnsOkForEmptyAvailableSlots() throws Exception {
        when(calendarAvailabilityService.findAvailability(org.mockito.ArgumentMatchers.eq("APP-TEST-002"),
                org.mockito.ArgumentMatchers.any())).thenReturn(new CalendarAvailabilityResult(
                "COMPLETED", "Asia/Seoul", 60, List.of()
        ));

        mockMvc.perform(post(ENDPOINT, "APP-TEST-002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots").isArray())
                .andExpect(jsonPath("$.availableSlots").isEmpty());
    }

    @Test
    void rejectsRequestWithoutSearchStart() throws Exception {
        assertInvalidRequest("{\"searchEnd\":\"2026-08-21T18:00:00+09:00\"}");
    }

    @Test
    void rejectsRequestWithoutSearchEnd() throws Exception {
        assertInvalidRequest("{\"searchStart\":\"2026-08-17T09:00:00+09:00\"}");
    }

    @Test
    void rejectsRequestWithSearchStartAtOrAfterSearchEnd() throws Exception {
        assertInvalidRequest("""
                {"searchStart":"2026-08-21T18:00:00+09:00","searchEnd":"2026-08-21T18:00:00+09:00"}
                """);
    }

    @Test
    void mapsApplicationNotFoundToNotFound() throws Exception {
        assertContextError(CalendarAvailabilityErrorCode.APPLICATION_NOT_FOUND, 404);
    }

    @Test
    void mapsInvalidApplicationStageToConflict() throws Exception {
        assertContextError(CalendarAvailabilityErrorCode.INVALID_APPLICATION_STAGE, 409);
    }

    @Test
    void mapsInterviewerNotAssignedToConflict() throws Exception {
        assertContextError(CalendarAvailabilityErrorCode.INTERVIEWER_NOT_ASSIGNED, 409);
    }

    @Test
    void mapsCalendarNotConfiguredToConflict() throws Exception {
        assertContextError(CalendarAvailabilityErrorCode.CALENDAR_NOT_CONFIGURED, 409);
    }

    @Test
    void mapsHermesFailureToBadGateway() throws Exception {
        when(calendarAvailabilityService.findAvailability(org.mockito.ArgumentMatchers.eq("APP-TEST-ERROR"),
                org.mockito.ArgumentMatchers.any())).thenThrow(new CalendarAvailabilityHermesException("invalid JSON"));

        mockMvc.perform(post(ENDPOINT, "APP-TEST-ERROR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("CALENDAR_AVAILABILITY_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("Calendar availability is temporarily unavailable."));
    }

    @Test
    void requestDoesNotExposeCalendarOrHolidayFields() {
        assertThat(Arrays.stream(CalendarAvailabilityRequest.class.getRecordComponents())
                .map(RecordComponent::getName))
                .containsExactly("searchStart", "searchEnd")
                .doesNotContain("calendarIds", "holidayDates", "timezone", "slotIntervalMinutes");
    }

    private void assertInvalidRequest(String body) throws Exception {
        mockMvc.perform(post(ENDPOINT, "APP-TEST-INVALID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CALENDAR_AVAILABILITY_REQUEST"));

        verify(calendarAvailabilityService, never()).findAvailability(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()
        );
    }

    private void assertContextError(CalendarAvailabilityErrorCode errorCode, int expectedStatus) throws Exception {
        when(calendarAvailabilityService.findAvailability(org.mockito.ArgumentMatchers.eq("APP-TEST-ERROR"),
                org.mockito.ArgumentMatchers.any())).thenThrow(new CalendarAvailabilityContextException(errorCode));

        mockMvc.perform(post(ENDPOINT, "APP-TEST-ERROR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.errorCode").value(errorCode.name()))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private String validRequestBody() {
        return """
                {"searchStart":"2026-08-17T09:00:00+09:00","searchEnd":"2026-08-21T18:00:00+09:00"}
                """;
    }

    private CalendarAvailabilityResult resultWithSlots() {
        return new CalendarAvailabilityResult(
                "COMPLETED",
                "Asia/Seoul",
                60,
                List.of(new CalendarAvailabilitySlot(
                        OffsetDateTime.parse("2026-08-18T09:00:00+09:00"),
                        OffsetDateTime.parse("2026-08-18T10:00:00+09:00")
                ))
        );
    }
}
