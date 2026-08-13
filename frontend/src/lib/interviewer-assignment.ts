import type { ApplicationStage } from "@/types/application-operation";

export type InterviewerAssignmentLabel = "배정 필요" | "배정 완료" | "해당 없음";

export function getInterviewerAssignmentLabel(
  currentStage: ApplicationStage,
  interviewerAssigned: boolean,
): InterviewerAssignmentLabel {
  if (currentStage !== "INTERVIEW") {
    return "해당 없음";
  }

  return interviewerAssigned ? "배정 완료" : "배정 필요";
}

export function isInterviewerAssignmentRequired(
  currentStage: ApplicationStage,
  interviewerAssigned: boolean,
): boolean {
  return getInterviewerAssignmentLabel(currentStage, interviewerAssigned) === "배정 필요";
}
