import { getApplicationStageLabel } from "@/components/dashboard/stage-badge";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import { isInterviewerAssignmentRequired } from "@/lib/interviewer-assignment";
import type { RecruitmentWorkPriority } from "@/types/recruitment-work-priority";

export function getRecruitmentWorkPriorityReason(priority: RecruitmentWorkPriority): string {
  const isStageDelayed = priority.hoursInCurrentStage >= 48;
  const hasPendingWork = priority.pendingWorkItemCount > 0;
  const needsInterviewerConfirmation = isInterviewerAssignmentRequired(
    priority.currentStage,
    priority.interviewerAssigned,
  );

  if (isStageDelayed) {
    const elapsedTime = formatElapsedStageTime(priority.hoursInCurrentStage).replace(" 경과", " 이상");
    const additionalIssues = [
      hasPendingWork ? `미처리 업무 ${priority.pendingWorkItemCount}건` : null,
      needsInterviewerConfirmation ? "면접관 확정이 필요한 상태" : null,
    ].filter((issue): issue is string => issue !== null);

    if (additionalIssues.length === 0) {
      return `${getApplicationStageLabel(priority.currentStage)} 단계가 ${elapsedTime} 진행되고 있습니다.`;
    }

    return `${getApplicationStageLabel(priority.currentStage)} 단계가 ${elapsedTime} 진행되고 있으며, ${joinKoreanList(additionalIssues)}입니다.`;
  }

  if (hasPendingWork && needsInterviewerConfirmation) {
    return `미처리 업무 ${priority.pendingWorkItemCount}건과 면접관 확정이 필요한 상태입니다.`;
  }

  if (hasPendingWork) {
    return `미처리 업무 ${priority.pendingWorkItemCount}건이 있습니다.`;
  }

  if (needsInterviewerConfirmation) {
    return "면접관 확정이 필요한 상태입니다.";
  }

  return formatFallbackMessage(priority.reason);
}

export function getRecruitmentWorkPriorityRecommendedAction(priority: RecruitmentWorkPriority): string {
  const isStageDelayed = priority.hoursInCurrentStage >= 48;
  const hasPendingWork = priority.pendingWorkItemCount > 0;
  const needsInterviewerConfirmation = isInterviewerAssignmentRequired(
    priority.currentStage,
    priority.interviewerAssigned,
  );

  if (isStageDelayed && hasPendingWork && needsInterviewerConfirmation) {
    return "현재 단계의 진행 상황과 미처리 업무를 확인하고, 채용팀의 면접관 확정 여부를 확인해 주세요.";
  }

  if (isStageDelayed && hasPendingWork) {
    return "현재 단계의 진행 상황과 미처리 업무를 확인해 주세요.";
  }

  if (isStageDelayed && needsInterviewerConfirmation) {
    return "현재 단계의 진행 상황과 채용팀의 면접관 확정 여부를 확인해 주세요.";
  }

  if (hasPendingWork && needsInterviewerConfirmation) {
    return "미처리 업무를 확인하고, 채용팀의 면접관 확정 여부를 확인해 주세요.";
  }

  if (isStageDelayed) {
    return "현재 단계의 진행 상황을 확인해 주세요.";
  }

  if (hasPendingWork) {
    return "미처리 업무를 확인해 주세요.";
  }

  if (needsInterviewerConfirmation) {
    return "채용팀의 면접관 확정 여부를 확인해 주세요.";
  }

  return formatFallbackMessage(priority.recommendedAction);
}

function joinKoreanList(items: string[]): string {
  if (items.length === 1) {
    return items[0];
  }

  return `${items.slice(0, -1).join(", ")}과 ${items.at(-1)}`;
}

function formatFallbackMessage(message: string): string {
  return message
    .replaceAll("INTERVIEW", "면접")
    .replaceAll("DOCUMENT_REVIEW", "서류 검토")
    .replaceAll("DECISION", "최종 결정")
    .replaceAll("STAGE_DELAY", "현재 단계의 진행 지연")
    .replaceAll("PENDING_WORK", "미처리 업무")
    .replaceAll("INTERVIEWER_NOT_ASSIGNED", "면접관 확정 필요")
    .replaceAll("MULTIPLE_ISSUES", "여러 확인이 필요한 사항")
    .replace(/(\d+)시간/g, (_, hours: string) => formatElapsedStageTime(Number(hours)))
    .replaceAll("인터뷰 인터뷰어", "면접관")
    .replaceAll("인터뷰어", "면접관")
    .replaceAll("미할당", "확정 필요")
    .replaceAll("검토 대기 중 작업", "미처리 업무")
    .replaceAll("pending work", "미처리 업무")
    .replaceAll("HR 업무", "업무");
}
