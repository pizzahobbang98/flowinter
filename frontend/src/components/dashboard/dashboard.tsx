import { ApplicationQueue } from "@/components/dashboard/application-queue";
import { SummaryCards } from "@/components/dashboard/summary-cards";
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
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950">HR 채용 운영 대시보드</h1>
            <p className="mt-2 text-sm text-slate-600">현재 진행 중인 지원자의 채용 운영 현황을 확인합니다.</p>
          </div>
          <p className="rounded-full bg-white px-3 py-1.5 text-sm font-medium text-slate-600 shadow-sm ring-1 ring-slate-200">
            운영 현황
          </p>
        </header>

        <div className="mt-8">
          <SummaryCards
            metrics={[
              { label: "진행 중 지원자", value: applications.length, detail: "현재 채용 절차 진행 중", icon: "◌", tone: "neutral" },
              { label: "지연 지원자", value: delayedApplications, detail: "단계 체류 48시간 이상", icon: "◷", tone: "warning" },
              { label: "처리 대기 업무", value: pendingWorkItems, detail: "미완료 운영 업무", icon: "✓", tone: "neutral" },
              { label: "면접관 미배정", value: unassignedInterviews, detail: "면접 단계에서 면접관 미배정", icon: "!", tone: "attention" },
            ]}
          />
        </div>

        <div className="mt-8">
          <ApplicationQueue applications={applications} />
        </div>
      </div>
    </main>
  );
}
