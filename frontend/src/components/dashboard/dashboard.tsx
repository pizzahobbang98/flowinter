import { DashboardInteractions } from "@/components/dashboard/dashboard-interactions";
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
    (application) => application.currentStage === "INTERVIEW" && !application.interviewerAssigned,
  ).length;

  return (
    <main className="min-h-screen bg-[#f5f7fb] px-5 py-8 sm:px-8 lg:px-12">
      <div className="mx-auto max-w-7xl">
        <header className="flex flex-col gap-2 border-b border-slate-200 pb-7 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.18em] text-indigo-600">Flowinter</p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950">채용 진행 현황</h1>
            <p className="mt-2 text-sm text-slate-600">현재 진행 중인 채용과 확인이 필요한 업무를 한눈에 확인하세요.</p>
          </div>
          <p className="rounded-full bg-white px-3 py-1.5 text-sm font-medium text-slate-600 shadow-sm ring-1 ring-slate-200">
            채용 현황
          </p>
        </header>

        <DashboardInteractions
          applications={applications}
          metrics={[
            { id: "active", label: "진행 중 지원자", value: applications.length, detail: "현재 채용 절차가 진행 중인 지원자", icon: "◌", tone: "neutral" },
            { id: "delayed", label: "진행 지연 지원자", value: delayedApplications, detail: "현재 단계에서 48시간 이상 경과", icon: "◷", tone: "warning" },
            { id: "pendingWork", label: "미처리 HR 업무", value: pendingWorkItems, detail: "HR 담당자의 확인·처리가 필요한 업무", icon: "✓", tone: "neutral" },
            { id: "unassignedInterview", label: "면접관 배정 필요", value: unassignedInterviews, detail: "면접 단계에서 아직 면접관이 배정되지 않음", icon: "!", tone: "attention" },
          ]}
        />
      </div>
    </main>
  );
}
