import { StageBadge } from "@/components/dashboard/stage-badge";
import { RiskAnalysisButton } from "@/components/dashboard/risk-analysis-button";
import type { ApplicationOperationSummary } from "@/types/application-operation";

function AssignmentStatus({ assigned }: { assigned: boolean }) {
  return assigned ? (
    <span className="inline-flex items-center gap-2 text-sm font-medium text-emerald-700">
      <span aria-hidden="true" className="h-2 w-2 rounded-full bg-emerald-500" />
      Assigned
    </span>
  ) : (
    <span className="inline-flex items-center gap-2 text-sm font-medium text-rose-700">
      <span aria-hidden="true" className="h-2 w-2 rounded-full bg-rose-500" />
      Not assigned
    </span>
  );
}

export function ApplicationQueue({ applications }: { applications: ApplicationOperationSummary[] }) {
  if (applications.length === 0) {
    return (
      <section className="rounded-2xl border border-slate-200 bg-white px-6 py-16 text-center shadow-sm">
        <p className="text-lg font-semibold text-slate-900">No active applications</p>
        <p className="mt-2 text-sm text-slate-500">There are no applications currently requiring HR operations.</p>
      </section>
    );
  }

  return (
    <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
      <div className="flex flex-col gap-1 border-b border-slate-100 px-6 py-5 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h2 className="text-lg font-semibold text-slate-950">Application operations queue</h2>
          <p className="mt-1 text-sm text-slate-500">Current operational state for active applications.</p>
        </div>
        <p className="text-sm font-medium text-slate-500">{applications.length} active</p>
      </div>
      <div className="overflow-x-auto">
        <table className="min-w-[960px] w-full border-collapse text-left">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-6 py-3 font-semibold">Candidate</th>
              <th className="px-6 py-3 font-semibold">Job</th>
              <th className="px-6 py-3 font-semibold">Current stage</th>
              <th className="px-6 py-3 font-semibold">Time in stage</th>
              <th className="px-6 py-3 font-semibold">Pending work</th>
              <th className="px-6 py-3 font-semibold">Interviewer</th>
              <th className="px-6 py-3 font-semibold">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {applications.map((application) => {
              const isDelayed = application.hoursInCurrentStage >= 48;
              return (
                <tr className="hover:bg-slate-50/80" key={application.applicationId}>
                  <td className="px-6 py-4 text-sm font-semibold text-slate-900">{application.candidateName}</td>
                  <td className="px-6 py-4 text-sm text-slate-600">{application.jobTitle}</td>
                  <td className="px-6 py-4"><StageBadge stage={application.currentStage} /></td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2 text-sm font-medium text-slate-800">
                      {application.hoursInCurrentStage}h
                      {isDelayed && (
                        <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">
                          Delayed
                        </span>
                      )}
                    </div>
                  </td>
                  <td className="px-6 py-4 text-sm text-slate-700">
                    {application.pendingWorkItemCount === 0
                      ? "No pending work"
                      : `${application.pendingWorkItemCount} pending`}
                  </td>
                  <td className="px-6 py-4"><AssignmentStatus assigned={application.interviewerAssigned} /></td>
                  <td className="px-6 py-4">
                    <RiskAnalysisButton applicationId={application.applicationId} />
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </section>
  );
}
