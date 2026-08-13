import type { ApplicationStage } from "@/types/application-operation";

export type RecruitmentWorkPriority = {
  applicationId: string;
  candidateName: string;
  jobTitle: string;
  currentStage: ApplicationStage;
  hoursInCurrentStage: number;
  pendingWorkItemCount: number;
  interviewerAssigned: boolean;
  reason: string;
  recommendedAction: string;
};

export type RecruitmentWorkPriorityResult = {
  priorities: RecruitmentWorkPriority[];
};
