import type { ApplicationStage } from "@/types/application-operation";

export type InterviewerAssignmentLabel = "면접관 확정 필요" | "확정 완료" | "해당 없음";

export function getInterviewerAssignmentLabel(
  currentStage: ApplicationStage,
  interviewerAssigned: boolean,
): InterviewerAssignmentLabel {
  if (currentStage !== "INTERVIEW") {
    return "해당 없음";
  }

  return interviewerAssigned ? "확정 완료" : "면접관 확정 필요";
}

export function isInterviewerAssignmentRequired(
  currentStage: ApplicationStage,
  interviewerAssigned: boolean,
): boolean {
  return getInterviewerAssignmentLabel(currentStage, interviewerAssigned) === "면접관 확정 필요";
}
