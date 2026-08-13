import type {
  InterviewerCandidate,
  InterviewerCandidatesResponse,
} from "@/types/interviewer-candidate";

function isInterviewerCandidate(value: unknown): value is InterviewerCandidate {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const interviewer = value as Record<string, unknown>;
  return (
    typeof interviewer.id === "string" &&
    typeof interviewer.name === "string" &&
    typeof interviewer.email === "string" &&
    typeof interviewer.roleTitle === "string"
  );
}

export async function getInterviewerCandidates(
  applicationId: string,
): Promise<InterviewerCandidatesResponse> {
  const response = await fetch(
    `/api/applications/${encodeURIComponent(applicationId)}/interviewer-candidates`,
  );

  if (!response.ok) {
    throw new Error("Interviewer candidates could not be loaded.");
  }

  const payload: unknown = await response.json();
  if (typeof payload !== "object" || payload === null) {
    throw new Error("Interviewer candidate response has an unexpected format.");
  }

  const responsePayload = payload as Record<string, unknown>;
  const team = responsePayload.team;
  const interviewers = responsePayload.interviewers;
  if (
    typeof team !== "object" ||
    team === null ||
    typeof (team as Record<string, unknown>).name !== "string" ||
    !Array.isArray(interviewers) ||
    !interviewers.every(isInterviewerCandidate)
  ) {
    throw new Error("Interviewer candidate response has an unexpected format.");
  }

  return {
    team: { name: (team as Record<string, string>).name },
    interviewers,
  };
}
