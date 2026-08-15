import type {
  CalendarAvailabilityRequest,
  CalendarAvailabilityResponse,
  CalendarAvailabilitySlot,
} from "@/types/calendar-availability";

export class CalendarAvailabilityRequestError extends Error {
  constructor(
    message: string,
    readonly errorCode?: string,
  ) {
    super(message);
  }
}

function isCalendarAvailabilitySlot(value: unknown): value is CalendarAvailabilitySlot {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const slot = value as Record<string, unknown>;
  return typeof slot.start === "string" && typeof slot.end === "string";
}

function isCalendarAvailabilityResponse(value: unknown): value is CalendarAvailabilityResponse {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const response = value as Record<string, unknown>;
  return (
    typeof response.status === "string" &&
    typeof response.timezone === "string" &&
    typeof response.durationMinutes === "number" &&
    Array.isArray(response.availableSlots) &&
    response.availableSlots.every(isCalendarAvailabilitySlot)
  );
}

function getErrorDetail(payload: unknown): { errorCode?: string; message?: string } {
  if (typeof payload !== "object" || payload === null) {
    return {};
  }

  const error = payload as Record<string, unknown>;
  return {
    errorCode: typeof error.errorCode === "string" ? error.errorCode : undefined,
    message: typeof error.message === "string"
      ? error.message
      : typeof error.detail === "string"
        ? error.detail
        : undefined,
  };
}

export async function getCalendarAvailability(
  applicationCode: string,
  request: CalendarAvailabilityRequest,
): Promise<CalendarAvailabilityResponse> {
  const response = await fetch(
    `/api/applications/by-code/${encodeURIComponent(applicationCode)}/calendar-availability`,
    {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({
        searchStart: request.searchStart,
        searchEnd: request.searchEnd,
      }),
    },
  );
  const payload: unknown = await response.json().catch(() => null);

  if (!response.ok) {
    const error = getErrorDetail(payload);
    throw new CalendarAvailabilityRequestError(
      error.message ?? "면접 가능 시간을 조회하지 못했습니다.",
      error.errorCode,
    );
  }

  if (!isCalendarAvailabilityResponse(payload)) {
    throw new CalendarAvailabilityRequestError("면접 가능 시간 응답 형식이 올바르지 않습니다.");
  }

  return payload;
}
