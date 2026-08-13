export type ApplicationStage = "DOCUMENT_REVIEW" | "INTERVIEW" | "DECISION";

export type ApplicationOperationSummary = {
  applicationId: string;
  candidateName: string;
  candidateEmail: string;
  jobTitle: string;
  currentStage: ApplicationStage;
  hoursInCurrentStage: number;
  pendingWorkItemCount: number;
  interviewerAssigned: boolean;
};
