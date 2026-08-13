import type { ReactNode } from "react";

type SummaryMetric = {
  label: string;
  value: number;
  detail: string;
  icon: ReactNode;
  tone: "neutral" | "warning" | "attention";
};

const toneStyles: Record<SummaryMetric["tone"], string> = {
  neutral: "border-slate-200 bg-white text-slate-900",
  warning: "border-amber-200 bg-amber-50 text-amber-950",
  attention: "border-rose-200 bg-rose-50 text-rose-950",
};

export function SummaryCards({ metrics }: { metrics: SummaryMetric[] }) {
  return (
    <section aria-label="Operations summary" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {metrics.map((metric) => (
        <article className={`rounded-2xl border p-5 shadow-sm ${toneStyles[metric.tone]}`} key={metric.label}>
          <div className="flex items-start justify-between gap-4">
            <p className="text-sm font-medium text-slate-600">{metric.label}</p>
            <span aria-hidden="true" className="text-xl">{metric.icon}</span>
          </div>
          <p className="mt-4 text-3xl font-bold tracking-tight">{metric.value}</p>
          <p className="mt-2 text-sm text-slate-600">{metric.detail}</p>
        </article>
      ))}
    </section>
  );
}
