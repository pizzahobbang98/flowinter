package com.flowinter.calendaravailability.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.flowinter.integration.hermes.HermesClient;
import com.flowinter.integration.hermes.HermesClientException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CalendarAvailabilityHermesService {

    private final HermesClient hermesClient;
    private final ObjectMapper objectMapper;

    public CalendarAvailabilityHermesService(HermesClient hermesClient, ObjectMapper objectMapper) {
        this.hermesClient = hermesClient;
        this.objectMapper = objectMapper;
    }

    public CalendarAvailabilityResult requestAvailability(CalendarAvailabilityHermesRequest request) {
        validate(request);

        String response;
        try {
            response = hermesClient.chat(buildPrompt(request));
        } catch (HermesClientException exception) {
            throw new CalendarAvailabilityHermesException(
                    "Could not get calendar availability from Hermes", exception
            );
        }
        return parseResult(response);
    }

    private void validate(CalendarAvailabilityHermesRequest request) {
        if (request == null
                || request.calendarIds() == null
                || request.calendarIds().isEmpty()
                || request.calendarIds().stream().anyMatch(calendarId -> !StringUtils.hasText(calendarId))
                || request.searchStart() == null
                || request.searchEnd() == null
                || request.durationMinutes() == null
                || !StringUtils.hasText(request.timezone())
                || request.slotIntervalMinutes() == null
                || request.holidayDates() == null) {
            throw new IllegalArgumentException(
                    "calendarIds, searchStart, searchEnd, durationMinutes, timezone, slotIntervalMinutes, and holidayDates are required"
            );
        }
    }

    private String buildPrompt(CalendarAvailabilityHermesRequest request) {
        return """
                This is a calendar availability lookup.
                You MUST use the project-local get_calendar_availability tool.
                Pass every supplied tool argument exactly as provided. Do not infer, transform, normalize, supplement, or omit any value.
                Do not calculate calendar times yourself.
                Do not calculate availableSlots yourself.
                Do not add, remove, or reorder availableSlots from the tool result.
                Do not calculate or output a slot count or any other derived field.
                Do not infer the meaning of holidayDates or infer weekdays from them.

                Use this exact JSON object as the get_calendar_availability tool arguments:
                %s

                After the tool returns, respond with JSON only and do not use a Markdown code fence.
                Base the response only on the tool result. Return exactly these fields and no others:
                {"status":"COMPLETED","timezone":"Asia/Seoul","durationMinutes":60,"availableSlots":[{"start":"...","end":"..."}]}
                Do not recalculate, modify, add, delete, or reorder availableSlots. Do not include requestId, slotCount, or any derived field.
                """.formatted(serializeRequest(request));
    }

    private String serializeRequest(CalendarAvailabilityHermesRequest request) {
        try {
            return objectMapper.writer()
                    .without(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                    .writeValueAsString(request);
        } catch (JsonProcessingException exception) {
            throw new CalendarAvailabilityHermesException(
                    "Calendar availability request could not be serialized", exception
            );
        }
    }

    private CalendarAvailabilityResult parseResult(String response) {
        if (!StringUtils.hasText(response)) {
            throw new CalendarAvailabilityHermesException("Hermes calendar availability response was blank");
        }

        try {
            CalendarAvailabilityResult result = objectMapper.readerFor(CalendarAvailabilityResult.class)
                    .without(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                    .readValue(response);
            if (result == null
                    || !StringUtils.hasText(result.status())
                    || !StringUtils.hasText(result.timezone())
                    || result.durationMinutes() == null
                    || result.availableSlots() == null) {
                throw new CalendarAvailabilityHermesException(
                        "Hermes calendar availability response did not contain required fields"
                );
            }

            return result;
        } catch (JsonProcessingException exception) {
            throw new CalendarAvailabilityHermesException(
                    "Hermes calendar availability response was not valid JSON", exception
            );
        }
    }
}
