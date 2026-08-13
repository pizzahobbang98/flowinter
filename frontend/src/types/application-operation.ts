export type ApplicationStage = "DOCUMENT_REVIEW" | "INTERVIEW" | "DECISION";

export type ApplicationOperationSummary = {
  applicationId: string;
  applicationCode: string;
  candidateName: string;
  candidateEmail: string;
  jobTitle: string;
  currentStage: ApplicationStage;
  hoursInCurrentStage: number;
  pendingWorkItemCount: number;
  interviewerAssigned: boolean;
};
