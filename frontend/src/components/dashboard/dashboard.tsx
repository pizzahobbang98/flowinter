import { DashboardInteractions } from "@/components/dashboard/dashboard-interactions";
import { isInterviewerAssignmentRequired } from "@/lib/interviewer-assignment";
import type { ApplicationOperationSummary } from "@/types/application-operation";

const DELAYED_APPLICATION_THRESHOLD_HOURS = 48;

export function Dashboard({ applications }: { applications: ApplicationOperationSummary[] }) {
  const delayedApplications = applications.filter(
    (application) => application.hoursInCurrentStage >= DELAYED_APPLICATION_THRESHOLD_HOURS,
  ).length;
  const pendingWorkItems = applications.reduce(
    (total, application) => total + application.pendingWorkItemCount,
    0,
  );
  const unassignedInterviews = applications.filter(
    (application) => isInterviewerAssignmentRequired(
      application.currentStage,
      application.interviewerAssigned,
    ),
  ).length;
  return (
    <main className="min-h-screen bg-[#f5f7fb] px-5 py-8 sm:px-8 lg:px-12">
      <div className="mx-auto max-w-7xl">
        <header className="border-b border-slate-200 pb-7">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.18em] text-indigo-600">Flowinter</p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950">채용 진행 현황</h1>
          </div>
        </header>

        <DashboardInteractions
          applications={applications}
          metrics={[
            { id: "active", label: "진행 중 지원자", value: applications.length, detail: "현재 채용 절차가 진행 중인 지원자", icon: "◌", tone: "neutral" },
            { id: "delayed", label: "진행 지연 지원자", value: delayedApplications, detail: "현재 단계가 2일 이상 진행 중인 지원자", icon: "◷", tone: "warning" },
            { id: "pendingWork", label: "미처리 업무", value: pendingWorkItems, detail: "아직 처리하지 않은 업무", icon: null, tone: "neutral" },
            { id: "interviewerConfirmation", label: "면접관 확정 필요", value: unassignedInterviews, detail: "면접관 확정 후 일정 조율이 필요한 지원자", icon: "!", tone: "attention" },
          ]}
        />
      </div>
    </main>
  );
}
