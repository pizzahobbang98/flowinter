package com.flowinter.calendaravailability.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.integration.hermes.HermesClient;
import com.flowinter.integration.hermes.HermesClientException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalendarAvailabilityHermesServiceTest {

    private final HermesClient hermesClient = mock(HermesClient.class);
    private final CalendarAvailabilityHermesService calendarAvailabilityHermesService =
            new CalendarAvailabilityHermesService(hermesClient, new ObjectMapper().findAndRegisterModules());

    @Test
    void parsesCompleteCalendarAvailabilityResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"status":"COMPLETED","timezone":"Asia/Seoul","durationMinutes":60,"availableSlots":[{"start":"2026-08-20T09:00:00+09:00","end":"2026-08-20T10:00:00+09:00"}]}
                """);

        CalendarAvailabilityResult result = calendarAvailabilityHermesService.requestAvailability(request());

        assertThat(result.status()).isEqualTo("COMPLETED");
        assertThat(result.timezone()).isEqualTo("Asia/Seoul");
        assertThat(result.durationMinutes()).isEqualTo(60);
        assertThat(result.availableSlots()).containsExactly(new CalendarAvailabilitySlot(
                OffsetDateTime.parse("2026-08-20T09:00:00+09:00"),
                OffsetDateTime.parse("2026-08-20T10:00:00+09:00")
        ));
    }

    @Test
    void preservesAvailableSlotOrderFromHermesResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"status":"COMPLETED","timezone":"Asia/Seoul","durationMinutes":60,"availableSlots":[{"start":"2026-08-20T13:00:00+09:00","end":"2026-08-20T14:00:00+09:00"},{"start":"2026-08-20T09:00:00+09:00","end":"2026-08-20T10:00:00+09:00"}]}
                """);

        CalendarAvailabilityResult result = calendarAvailabilityHermesService.requestAvailability(request());

        assertThat(result.availableSlots()).extracting(CalendarAvailabilitySlot::start)
                .containsExactly(
                        OffsetDateTime.parse("2026-08-20T13:00:00+09:00"),
                        OffsetDateTime.parse("2026-08-20T09:00:00+09:00")
                );
        assertThat(result.availableSlots()).extracting(CalendarAvailabilitySlot::end)
                .containsExactly(
                        OffsetDateTime.parse("2026-08-20T14:00:00+09:00"),
                        OffsetDateTime.parse("2026-08-20T10:00:00+09:00")
                );
    }

    @Test
    void acceptsCompletedResponseWithNoAvailableSlots() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"status":"COMPLETED","timezone":"Asia/Seoul","durationMinutes":60,"availableSlots":[]}
                """);

        CalendarAvailabilityResult result = calendarAvailabilityHermesService.requestAvailability(request());

        assertThat(result.availableSlots()).isEmpty();
    }

    @Test
    void rejectsBlankHermesResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn(" ");

        assertThatThrownBy(() -> calendarAvailabilityHermesService.requestAvailability(request()))
                .isInstanceOf(CalendarAvailabilityHermesException.class)
                .hasMessage("Hermes calendar availability response was blank");
    }

    @Test
    void rejectsInvalidJsonHermesResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("not-json");

        assertThatThrownBy(() -> calendarAvailabilityHermesService.requestAvailability(request()))
                .isInstanceOf(CalendarAvailabilityHermesException.class)
                .hasMessage("Hermes calendar availability response was not valid JSON");
    }

    @Test
    void translatesHermesClientFailureToCalendarAvailabilityException() {
        HermesClientException hermesException = new HermesClientException(
                "Hermes Gateway returned HTTP 401"
        );
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenThrow(hermesException);

        assertThatThrownBy(() -> calendarAvailabilityHermesService.requestAvailability(request()))
                .isInstanceOfSatisfying(CalendarAvailabilityHermesException.class, exception -> {
                    assertThat(exception).hasMessage("Could not get calendar availability from Hermes");
                    assertThat(exception.getCause()).isSameAs(hermesException);
                });
    }

    @Test
    void sendsToolInstructionExactInputsAndNoDerivedSlotInstructions() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"status":"COMPLETED","timezone":"Asia/Seoul","durationMinutes":60,"availableSlots":[]}
                """);

        calendarAvailabilityHermesService.requestAvailability(request());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(hermesClient).chat(prompt.capture());

        assertThat(prompt.getValue())
                .contains("get_calendar_availability")
                .contains("calendarIds")
                .contains("calendar-one@example.test")
                .contains("calendar-two@example.test")
                .contains("2026-08-20T09:00:00+09:00")
                .contains("2026-08-20T18:00:00+09:00")
                .contains("durationMinutes")
                .contains("slotIntervalMinutes")
                .contains("holidayDates")
                .contains("2026-08-21")
                .contains("Do not calculate calendar times yourself.")
                .contains("Do not calculate availableSlots yourself.")
                .contains("Do not add, remove, or reorder availableSlots from the tool result.")
                .contains("Do not calculate or output a slot count or any other derived field.")
                .contains("Do not infer the meaning of holidayDates or infer weekdays from them.")
                .contains("JSON only and do not use a Markdown code fence.");
    }

    @Test
    void resultDoesNotContainDerivedSlotCount() {
        assertThat(Arrays.stream(CalendarAvailabilityResult.class.getRecordComponents())
                .map(RecordComponent::getName))
                .doesNotContain("slotCount");
    }

    private CalendarAvailabilityHermesRequest request() {
        return new CalendarAvailabilityHermesRequest(
                List.of("calendar-one@example.test", "calendar-two@example.test"),
                OffsetDateTime.parse("2026-08-20T09:00:00+09:00"),
                OffsetDateTime.parse("2026-08-20T18:00:00+09:00"),
                60,
                "Asia/Seoul",
                30,
                List.of(LocalDate.parse("2026-08-21"))
        );
    }
}
