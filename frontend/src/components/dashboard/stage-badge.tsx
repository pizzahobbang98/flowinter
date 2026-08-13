import type { ApplicationStage } from "@/types/application-operation";

const stageLabels: Record<ApplicationStage, string> = {
  DOCUMENT_REVIEW: "Document Review",
  INTERVIEW: "Interview",
  DECISION: "Decision",
};

const stageStyles: Record<ApplicationStage, string> = {
  DOCUMENT_REVIEW: "border-sky-200 bg-sky-50 text-sky-700",
  INTERVIEW: "border-violet-200 bg-violet-50 text-violet-700",
  DECISION: "border-amber-200 bg-amber-50 text-amber-700",
};

export function StageBadge({ stage }: { stage: ApplicationStage }) {
  return (
    <span
      className={`inline-flex rounded-full border px-2.5 py-1 text-xs font-semibold ${stageStyles[stage]}`}
    >
      {stageLabels[stage]}
    </span>
  );
}
