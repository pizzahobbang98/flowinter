import { getBackendBaseUrl } from "@/lib/backend";
import { NextResponse } from "next/server";

export async function POST() {
  try {
    const backendResponse = await fetch(
      `${getBackendBaseUrl()}/api/recruitment-work-priorities/analyze`,
      {
        method: "POST",
        cache: "no-store",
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
      { detail: "Recruitment work priority analysis is temporarily unavailable." },
      { status: 502 },
    );
  }
}
