"use client";

import { StageBadge } from "@/components/dashboard/stage-badge";
import type { SummaryKind } from "@/components/dashboard/summary-cards";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import { useEffect } from "react";

const dialogCopy: Record<SummaryKind, { title: string; description: string; empty: string }> = {
  active: {
    title: "진행 중 지원자",
    description: "현재 채용 절차가 진행 중인 지원자입니다.",
    empty: "현재 진행 중인 지원자가 없습니다.",
  },
  delayed: {
    title: "지연 지원자",
    description: "단계 체류 시간이 48시간 이상인 지원자입니다.",
    empty: "현재 지연된 지원자가 없습니다.",
  },
  pendingWork: {
    title: "처리 대기 업무",
    description: "처리 대기 업무가 하나 이상 있는 지원자입니다.",
    empty: "처리 대기 업무가 있는 지원자가 없습니다.",
  },
  unassignedInterview: {
    title: "면접관 미배정",
    description: "면접 단계이지만 면접관이 배정되지 않은 지원자입니다.",
    empty: "면접관 미배정 지원자가 없습니다.",
  },
};

export function SummaryDetailDialog({
  applications,
  summaryKind,
  onClose,
  onSelectApplication,
}: {
  applications: ApplicationOperationSummary[];
  summaryKind: SummaryKind;
  onClose: () => void;
  onSelectApplication: (application: ApplicationOperationSummary) => void;
}) {
  const copy = dialogCopy[summaryKind];

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onClose();
      }
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  return (
    <div className="fixed inset-0 z-50 flex items-end bg-slate-950/40 p-0 sm:items-center sm:p-6" onClick={onClose} role="presentation">
      <section
        aria-labelledby="summary-detail-title"
        aria-modal="true"
        className="max-h-[90vh] w-full overflow-y-auto rounded-t-2xl bg-white p-6 shadow-2xl sm:max-w-3xl sm:rounded-2xl"
        onClick={(event) => event.stopPropagation()}
        role="dialog"
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">운영 현황 상세</p>
            <h2 className="mt-1 text-2xl font-bold text-slate-950" id="summary-detail-title">{copy.title}</h2>
            <p className="mt-2 text-sm text-slate-600">{copy.description}</p>
          </div>
          <button
            aria-label="상세보기 닫기"
            className="rounded-lg px-3 py-2 text-sm font-semibold text-slate-600 transition hover:bg-slate-100 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
            onClick={onClose}
            type="button"
          >
            닫기
          </button>
        </div>

        {applications.length === 0 ? (
          <p className="mt-8 rounded-xl border border-slate-200 bg-slate-50 px-5 py-10 text-center text-sm text-slate-600">{copy.empty}</p>
        ) : (
          <ul className="mt-7 divide-y divide-slate-100 rounded-xl border border-slate-200">
            {applications.map((application) => (
              <li key={application.applicationId}>
                <button
                  className="flex w-full flex-col gap-3 px-5 py-4 text-left transition hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-indigo-600 sm:flex-row sm:items-center sm:justify-between"
                  onClick={() => onSelectApplication(application)}
                  type="button"
                >
                  <span>
                    <span className="block text-sm font-semibold text-slate-950">{application.candidateName}</span>
                    <span className="mt-1 block text-sm text-slate-600">{application.jobTitle}</span>
                  </span>
                  <span className="flex flex-wrap items-center gap-2 text-sm text-slate-700">
                    {summaryKind !== "pendingWork" && <StageBadge stage={application.currentStage} />}
                    {summaryKind !== "pendingWork" && <span>{application.hoursInCurrentStage}시간</span>}
                    {summaryKind === "pendingWork" && <span>처리 대기 {application.pendingWorkItemCount}건</span>}
                    {summaryKind === "unassignedInterview" && <span className="font-medium text-rose-700">면접관 미배정</span>}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
