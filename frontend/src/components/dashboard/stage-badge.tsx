import type { ApplicationStage } from "@/types/application-operation";

const stageLabels: Record<ApplicationStage, string> = {
  DOCUMENT_REVIEW: "서류 검토",
  INTERVIEW: "면접",
  DECISION: "최종 결정",
};

const stageStyles: Record<ApplicationStage, string> = {
  DOCUMENT_REVIEW: "border-sky-200 bg-sky-50 text-sky-700",
  INTERVIEW: "border-indigo-200 bg-indigo-50 text-indigo-700",
  DECISION: "border-amber-200 bg-amber-50 text-amber-700",
};

export function getApplicationStageLabel(stage: ApplicationStage): string {
  return stageLabels[stage];
}

export function StageBadge({ stage }: { stage: ApplicationStage }) {
  return (
    <span
      className={`inline-flex rounded-full border px-2.5 py-1 text-xs font-semibold ${stageStyles[stage]}`}
    >
      {getApplicationStageLabel(stage)}
    </span>
  );
}
