"use client";

import { ApplicationDetailDialog } from "@/components/dashboard/application-detail-dialog";
import { ApplicationQueue } from "@/components/dashboard/application-queue";
import { SummaryCards, type SummaryKind, type SummaryMetric } from "@/components/dashboard/summary-cards";
import { SummaryDetailDialog } from "@/components/dashboard/summary-detail-dialog";
import { WorkPriorityAnalysisAction } from "@/components/dashboard/work-priority-analysis-action";
import { isInterviewerAssignmentRequired } from "@/lib/interviewer-assignment";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import { useState } from "react";

export function DashboardInteractions({
  applications,
  metrics,
}: {
  applications: ApplicationOperationSummary[];
  metrics: SummaryMetric[];
}) {
  const [selectedSummaryKind, setSelectedSummaryKind] = useState<SummaryKind | null>(null);
  const [selectedApplication, setSelectedApplication] = useState<ApplicationOperationSummary | null>(null);

  function filteredApplications(summaryKind: SummaryKind): ApplicationOperationSummary[] {
    return applications.filter((application) => {
      switch (summaryKind) {
        case "active":
          return true;
        case "delayed":
          return application.hoursInCurrentStage >= 48;
        case "pendingWork":
          return application.pendingWorkItemCount > 0;
        case "interviewerConfirmation":
          return isInterviewerAssignmentRequired(
            application.currentStage,
            application.interviewerAssigned,
          );
      }
    });
  }

  function openApplicationDetail(application: ApplicationOperationSummary) {
    setSelectedSummaryKind(null);
    setSelectedApplication(application);
  }

  return (
    <>
      <div className="mt-8">
        <SummaryCards metrics={metrics} onSelect={setSelectedSummaryKind} />
      </div>
      <div className="mt-8">
        <WorkPriorityAnalysisAction />
      </div>
      <div className="mt-8">
        <ApplicationQueue applications={applications} onOpenDetail={openApplicationDetail} />
      </div>
      {selectedSummaryKind !== null && (
        <SummaryDetailDialog
          applications={filteredApplications(selectedSummaryKind)}
          key={selectedSummaryKind}
          onClose={() => setSelectedSummaryKind(null)}
          onSelectApplication={openApplicationDetail}
          summaryKind={selectedSummaryKind}
        />
      )}
      {selectedApplication !== null && (
        <ApplicationDetailDialog
          application={selectedApplication}
          onClose={() => setSelectedApplication(null)}
        />
      )}
    </>
  );
}
