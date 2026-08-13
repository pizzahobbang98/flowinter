import type { ApplicationStage } from "@/types/application-operation";
import type {
  RecruitmentWorkPriority,
  RecruitmentWorkPriorityResult,
} from "@/types/recruitment-work-priority";

const applicationStages: readonly ApplicationStage[] = [
  "DOCUMENT_REVIEW",
  "INTERVIEW",
  "DECISION",
];

function isApplicationStage(value: unknown): value is ApplicationStage {
  return typeof value === "string" && applicationStages.includes(value as ApplicationStage);
}

function isRecruitmentWorkPriority(value: unknown): value is RecruitmentWorkPriority {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const priority = value as Record<string, unknown>;
  return (
    typeof priority.applicationId === "string" &&
    typeof priority.candidateName === "string" &&
    typeof priority.jobTitle === "string" &&
    isApplicationStage(priority.currentStage) &&
    typeof priority.hoursInCurrentStage === "number" &&
    typeof priority.pendingWorkItemCount === "number" &&
    typeof priority.interviewerAssigned === "boolean" &&
    typeof priority.reason === "string" &&
    typeof priority.recommendedAction === "string"
  );
}

export async function analyzeRecruitmentWorkPriorities(): Promise<RecruitmentWorkPriorityResult> {
  const response = await fetch("/api/recruitment-work-priorities/analyze", {
    method: "POST",
  });

  if (!response.ok) {
    throw new Error("Recruitment work priority analysis could not be completed.");
  }

  const payload: unknown = await response.json();
  if (typeof payload !== "object" || payload === null) {
    throw new Error("Recruitment work priority response has an unexpected format.");
  }

  const priorities = (payload as Record<string, unknown>).priorities;
  if (!Array.isArray(priorities) || !priorities.every(isRecruitmentWorkPriority)) {
    throw new Error("Recruitment work priority response has an unexpected format.");
  }

  return { priorities };
}
