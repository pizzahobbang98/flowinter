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
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950">HR Dashboard</h1>
            <p className="mt-2 text-sm text-slate-600">A clear view of the applications currently needing HR attention.</p>
          </div>
          <p className="rounded-full bg-white px-3 py-1.5 text-sm font-medium text-slate-600 shadow-sm ring-1 ring-slate-200">
            Live operations queue
          </p>
        </header>

        <div className="mt-8">
          <SummaryCards
            metrics={[
              { label: "Active Applications", value: applications.length, detail: "Currently in progress", icon: "◌", tone: "neutral" },
              { label: "Delayed Applications", value: delayedApplications, detail: "48 hours or longer in stage", icon: "◷", tone: "warning" },
              { label: "Pending Work Items", value: pendingWorkItems, detail: "Open HR operations work", icon: "✓", tone: "neutral" },
              { label: "Unassigned Interviews", value: unassignedInterviews, detail: "Interview stage without an interviewer", icon: "!", tone: "attention" },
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
