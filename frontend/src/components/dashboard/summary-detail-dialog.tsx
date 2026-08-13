"use client";

import { StageBadge } from "@/components/dashboard/stage-badge";
import type { SummaryKind } from "@/components/dashboard/summary-cards";
import { getInterviewerAssignmentLabel } from "@/lib/interviewer-assignment";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import { useEffect } from "react";

const dialogCopy: Record<SummaryKind, { title: string; description: string; empty: string }> = {
  active: {
    title: "진행 중 지원자",
    description: "현재 채용 절차가 진행 중인 지원자입니다.",
    empty: "현재 진행 중인 지원자가 없습니다.",
  },
  delayed: {
    title: "진행 지연 지원자",
    description: "현재 단계에서 48시간 이상 경과한 지원자입니다.",
    empty: "현재 진행이 지연된 지원자가 없습니다.",
  },
  pendingWork: {
    title: "미처리 HR 업무",
    description: "HR 담당자의 확인·처리가 필요한 업무입니다.",
    empty: "현재 미처리 HR 업무가 없습니다.",
  },
  unassignedInterview: {
    title: "면접관 배정 필요",
    description: "면접 단계에 있지만 아직 면접관이 배정되지 않은 지원자입니다.",
    empty: "현재 면접관 배정이 필요한 지원자가 없습니다.",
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
  const pendingWorkItemTotal = applications.reduce(
    (total, application) => total + application.pendingWorkItemCount,
    0,
  );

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
            <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">채용 현황 상세</p>
            <h2 className="mt-1 text-2xl font-bold text-slate-950" id="summary-detail-title">{copy.title}</h2>
            <p className="mt-2 text-sm text-slate-600">
              {summaryKind === "pendingWork"
                ? `총 ${pendingWorkItemTotal}건의 HR 업무가 ${applications.length}명의 지원자에게 남아 있습니다.`
                : copy.description}
            </p>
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
                    <span className="mt-1 block text-xs font-medium text-slate-500">지원번호 {application.applicationCode}</span>
                    <span className="mt-1 block text-sm text-slate-600">{application.jobTitle}</span>
                  </span>
                  <span className="flex flex-wrap items-center gap-2 text-sm text-slate-700">
                    {summaryKind !== "pendingWork" && <StageBadge stage={application.currentStage} />}
                    {summaryKind !== "pendingWork" && <span>{application.hoursInCurrentStage}시간</span>}
                    {summaryKind === "pendingWork" && <span>{application.pendingWorkItemCount}건</span>}
                    {summaryKind === "unassignedInterview" && (
                      <span className="font-medium text-rose-700">
                        {getInterviewerAssignmentLabel(
                          application.currentStage,
                          application.interviewerAssigned,
                        )}
                      </span>
                    )}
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
