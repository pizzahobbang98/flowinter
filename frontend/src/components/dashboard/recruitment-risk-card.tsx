import type { ApplicationOperationSummary } from "@/types/application-operation";
import type { RecruitmentRiskResult } from "@/types/recruitment-risk";

function formatIssueType(issueType: string): string {
  if (issueType === "MULTIPLE_ISSUES") {
    return "복합 운영 이슈";
  }

  return issueType
    .split("_")
    .filter(Boolean)
    .map((word) => `${word.slice(0, 1)}${word.slice(1).toLowerCase()}`)
    .join(" ");
}

function formatRiskLevel(riskLevel: string): string {
  return riskLevel === "HIGH" ? "높음" : riskLevel;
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
    <section aria-label={`${application.candidateName} 채용 운영 리스크 분석`} className="rounded-xl border border-indigo-100 bg-indigo-50/40 p-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">채용 운영 리스크 분석</p>
          <h3 className="mt-1 text-base font-semibold text-slate-950">
            {application.candidateName} <span className="font-normal text-slate-500">· {application.jobTitle}</span>
          </h3>
        </div>
        <span className={`inline-flex w-fit rounded-full border px-2.5 py-1 text-xs font-semibold ${riskLevelStyle(result.riskLevel)}`}>
          위험 수준: {formatRiskLevel(result.riskLevel)}
        </span>
      </div>

      <dl className="mt-5 grid gap-4 md:grid-cols-2">
        <div className="rounded-lg bg-white p-4 ring-1 ring-slate-200">
          <dt className="text-xs font-semibold tracking-wide text-slate-500">위험 유형</dt>
          <dd className="mt-2 text-sm font-semibold text-slate-900">{formatIssueType(result.issueType)}</dd>
        </div>
        {result.recommendedAction !== null && (
          <div className="rounded-lg bg-white p-4 ring-1 ring-indigo-100">
            <dt className="text-xs font-semibold tracking-wide text-indigo-700">권장 조치</dt>
            <dd className="mt-2 text-sm leading-6 text-slate-800">{result.recommendedAction}</dd>
          </div>
        )}
        {result.reason !== null && (
          <div className="rounded-lg bg-white p-4 ring-1 ring-slate-200 md:col-span-2">
            <dt className="text-xs font-semibold tracking-wide text-slate-500">분석 사유</dt>
            <dd className="mt-2 text-sm leading-6 text-slate-700">{result.reason}</dd>
          </div>
        )}
      </dl>

      <p className="mt-5 border-t border-indigo-100 pt-4 text-xs leading-5 text-slate-600">
        AI 기반 운영 보조 신호이며, 최종 판단은 HR 담당자가 수행합니다.
      </p>
    </section>
  );
}
