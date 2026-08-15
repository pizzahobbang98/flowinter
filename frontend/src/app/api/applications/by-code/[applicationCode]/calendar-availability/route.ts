import { getBackendBaseUrl } from "@/lib/backend";
import type { CalendarAvailabilityRequest } from "@/types/calendar-availability";
import { NextResponse } from "next/server";

type RouteContext = {
  params: Promise<{ applicationCode: string }>;
};

function isCalendarAvailabilityRequest(value: unknown): value is CalendarAvailabilityRequest {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const request = value as Record<string, unknown>;
  return typeof request.searchStart === "string" && typeof request.searchEnd === "string";
}

export async function POST(request: Request, { params }: RouteContext) {
  const body: unknown = await request.json().catch(() => null);
  if (!isCalendarAvailabilityRequest(body)) {
    return NextResponse.json(
      {
        errorCode: "INVALID_CALENDAR_AVAILABILITY_REQUEST",
        message: "조회 시작일과 종료일을 입력해 주세요.",
      },
      { status: 400 },
    );
  }

  const { applicationCode } = await params;

  try {
    const backendResponse = await fetch(
      `${getBackendBaseUrl()}/api/applications/by-code/${encodeURIComponent(applicationCode)}/calendar-availability`,
      {
        method: "POST",
        cache: "no-store",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({
          searchStart: body.searchStart,
          searchEnd: body.searchEnd,
        }),
      },
    );
    const responseBody = await backendResponse.text();
    const contentType = backendResponse.headers.get("content-type");

    return new Response(responseBody, {
      status: backendResponse.status,
      headers: contentType ? { "content-type": contentType } : undefined,
    });
  } catch {
    return NextResponse.json(
      {
        errorCode: "CALENDAR_AVAILABILITY_UNAVAILABLE",
        message: "면접 가능 시간 조회에 실패했습니다. 잠시 후 다시 시도해 주세요.",
      },
      { status: 502 },
    );
  }
}
