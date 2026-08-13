import type {
  ApplicationOperationSummary,
  ApplicationStage,
} from "@/types/application-operation";

const DEFAULT_BACKEND_BASE_URL = "http://localhost:8080";
const applicationStages: readonly ApplicationStage[] = [
  "DOCUMENT_REVIEW",
  "INTERVIEW",
  "DECISION",
];

function isApplicationStage(value: unknown): value is ApplicationStage {
  return typeof value === "string" && applicationStages.includes(value as ApplicationStage);
}

function isApplicationOperationSummary(value: unknown): value is ApplicationOperationSummary {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const summary = value as Record<string, unknown>;
  return (
    typeof summary.applicationId === "string" &&
    typeof summary.candidateName === "string" &&
    typeof summary.jobTitle === "string" &&
    isApplicationStage(summary.currentStage) &&
    typeof summary.hoursInCurrentStage === "number" &&
    typeof summary.pendingWorkItemCount === "number" &&
    typeof summary.interviewerAssigned === "boolean"
  );
}

export async function getApplicationOperations(): Promise<ApplicationOperationSummary[]> {
  const backendBaseUrl = process.env.BACKEND_BASE_URL ?? DEFAULT_BACKEND_BASE_URL;
  const response = await fetch(`${backendBaseUrl}/api/applications`, {
    cache: "no-store",
  });

  if (!response.ok) {
    throw new Error("Application operations could not be loaded.");
  }

  const payload: unknown = await response.json();
  if (!Array.isArray(payload) || !payload.every(isApplicationOperationSummary)) {
    throw new Error("Application operations response has an unexpected format.");
  }

  return payload;
}
