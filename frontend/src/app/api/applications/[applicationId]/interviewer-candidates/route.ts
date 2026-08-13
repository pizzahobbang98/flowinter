import { getBackendBaseUrl } from "@/lib/backend";
import { NextResponse } from "next/server";

type RouteContext = {
  params: Promise<{ applicationId: string }>;
};

export async function GET(_request: Request, { params }: RouteContext) {
  const { applicationId } = await params;

  try {
    const backendResponse = await fetch(
      `${getBackendBaseUrl()}/api/applications/${encodeURIComponent(applicationId)}/interviewer-candidates`,
      { cache: "no-store" },
    );
    const responseBody = await backendResponse.text();
    const contentType = backendResponse.headers.get("content-type");

    return new Response(responseBody, {
      status: backendResponse.status,
      headers: contentType ? { "content-type": contentType } : undefined,
    });
  } catch {
    return NextResponse.json(
      { detail: "Interviewer candidates are temporarily unavailable." },
      { status: 502 },
    );
  }
}
