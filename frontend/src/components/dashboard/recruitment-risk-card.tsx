import type { ApplicationOperationSummary } from "@/types/application-operation";
import type { RecruitmentRiskResult } from "@/types/recruitment-risk";

function formatIssueType(issueType: string): string {
  return issueType
    .split("_")
    .filter(Boolean)
    .map((word) => `${word.slice(0, 1)}${word.slice(1).toLowerCase()}`)
    .join(" ");
}

function riskLevelStyle(riskLevel: string): string {
  return riskLevel === "HIGH"
    ? "border-rose-200 bg-rose-50 text-rose-800"
    : "border-slate-200 bg-slate-50 text-slate-700";
}

export function RecruitmentRiskCard({
  application,
  result,
}: {
  application: ApplicationOperationSummary;
  result: RecruitmentRiskResult;
}) {
  return (
    <section aria-label={`Operational risk analysis for ${application.candidateName}`} className="rounded-xl border border-indigo-100 bg-indigo-50/40 p-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.12em] text-indigo-700">Operational Risk Analysis</p>
          <h3 className="mt-1 text-base font-semibold text-slate-950">
            {application.candidateName} <span className="font-normal text-slate-500">· {application.jobTitle}</span>
          </h3>
        </div>
        <span className={`inline-flex w-fit rounded-full border px-2.5 py-1 text-xs font-semibold ${riskLevelStyle(result.riskLevel)}`}>
          Risk Level: {result.riskLevel}
        </span>
      </div>

      <dl className="mt-5 grid gap-4 md:grid-cols-2">
        <div className="rounded-lg bg-white p-4 ring-1 ring-slate-200">
          <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">Issue Type</dt>
          <dd className="mt-2 text-sm font-semibold text-slate-900">{formatIssueType(result.issueType)}</dd>
        </div>
        {result.recommendedAction !== null && (
          <div className="rounded-lg bg-white p-4 ring-1 ring-indigo-100">
            <dt className="text-xs font-semibold uppercase tracking-wide text-indigo-700">Suggested Action</dt>
            <dd className="mt-2 text-sm leading-6 text-slate-800">{result.recommendedAction}</dd>
          </div>
        )}
        {result.reason !== null && (
          <div className="rounded-lg bg-white p-4 ring-1 ring-slate-200 md:col-span-2">
            <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">Reason</dt>
            <dd className="mt-2 text-sm leading-6 text-slate-700">{result.reason}</dd>
          </div>
        )}
      </dl>

      <p className="mt-5 border-t border-indigo-100 pt-4 text-xs leading-5 text-slate-600">
        AI-assisted operational signal · HR review required. This analysis supports HR review and is not a hiring decision.
      </p>
    </section>
  );
}
