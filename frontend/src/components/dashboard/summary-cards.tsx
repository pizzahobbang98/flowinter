import type { ReactNode } from "react";

export type SummaryKind = "active" | "delayed" | "pendingWork" | "interviewerConfirmation";

export type SummaryMetric = {
  id: SummaryKind;
  label: string;
  value: number;
  detail: string;
  icon: ReactNode;
  tone: "neutral" | "warning" | "attention";
};

const toneStyles: Record<SummaryMetric["tone"], string> = {
  neutral: "border-slate-200 bg-white text-slate-900",
  warning: "border-amber-200 bg-amber-50/70 text-amber-950",
  attention: "border-rose-200 bg-rose-50/70 text-rose-950",
};

export function SummaryCards({
  metrics,
  onSelect,
}: {
  metrics: SummaryMetric[];
  onSelect: (summaryKind: SummaryKind) => void;
}) {
  return (
    <section aria-label="채용 현황 요약" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {metrics.map((metric) => (
        <button
          aria-label={`${metric.label} 상세 보기`}
          className={`rounded-2xl border p-5 text-left shadow-sm transition hover:-translate-y-0.5 hover:shadow-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600 ${toneStyles[metric.tone]}`}
          key={metric.id}
          onClick={() => onSelect(metric.id)}
          type="button"
        >
          <div className="flex items-start justify-between gap-4">
            <p className="text-sm font-medium text-slate-600">{metric.label}</p>
            {metric.icon !== null && <span aria-hidden="true" className="text-xl">{metric.icon}</span>}
          </div>
          <p className="mt-4 text-3xl font-bold tracking-tight">{metric.value}</p>
          <p className="mt-2 text-sm text-slate-600">{metric.detail}</p>
        </button>
      ))}
    </section>
  );
}
