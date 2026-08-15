"use client";

import { CalendarAvailabilityAction } from "@/components/dashboard/calendar-availability-action";
import { getApplicationStageLabel, StageBadge } from "@/components/dashboard/stage-badge";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import {
  getInterviewerAssignmentLabel,
  isInterviewerAssignmentRequired,
} from "@/lib/interviewer-assignment";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import { useEffect } from "react";

export function ApplicationDetailDialog({
  application,
  onClose,
}: {
  application: ApplicationOperationSummary;
  onClose: () => void;
}) {
  const isDelayed = application.hoursInCurrentStage >= 48;
  const isUnassignedInterview = isInterviewerAssignmentRequired(
    application.currentStage,
    application.interviewerAssigned,
  );
  const interviewerAssignmentLabel = getInterviewerAssignmentLabel(
    application.currentStage,
    application.interviewerAssigned,
  );
  const operationMessages = [
    isDelayed ? `${getApplicationStageLabel(application.currentStage)} 단계가 ${formatElapsedStageTime(application.hoursInCurrentStage)} 진행 중입니다.` : null,
    application.pendingWorkItemCount > 0 ? `미처리 업무가 ${application.pendingWorkItemCount}건 있습니다.` : null,
    isUnassignedInterview ? "면접관 확정이 필요합니다." : null,
  ].filter((message): message is string => message !== null);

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
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4 sm:p-6" onClick={onClose} role="presentation">
      <section
        aria-labelledby="application-detail-title"
        aria-modal="true"
        className="max-h-[calc(100vh-2rem)] w-full max-w-3xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl sm:max-h-[90vh] sm:p-7"
        onClick={(event) => event.stopPropagation()}
        role="dialog"
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">지원자 채용 현황</p>
            <h2 className="mt-1 text-2xl font-bold text-slate-950" id="application-detail-title">{application.candidateName}</h2>
            <p className="mt-1 text-sm font-medium text-slate-700">{application.jobTitle}</p>
            <p className="mt-2 text-xs font-medium tracking-wide text-slate-500">지원번호 {application.applicationCode}</p>
            <p className="mt-1 text-sm text-slate-500">{application.candidateEmail}</p>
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

        <dl className="mt-7 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <DetailItem label="현재 단계"><StageBadge stage={application.currentStage} /></DetailItem>
          <DetailItem label="단계 경과">{formatElapsedStageTime(application.hoursInCurrentStage)}</DetailItem>
          <DetailItem label="진행 상태">
            <span className={isDelayed ? "font-semibold text-amber-800" : "font-semibold text-emerald-700"}>
              {isDelayed ? "진행 지연" : "정상 진행"}
            </span>
          </DetailItem>
          <DetailItem label="미처리 업무">{application.pendingWorkItemCount === 0 ? "없음" : `${application.pendingWorkItemCount}건`}</DetailItem>
          <DetailItem label="면접관 상태">{interviewerAssignmentLabel}</DetailItem>
        </dl>

        <section className="mt-7 rounded-xl border border-slate-200 bg-slate-50 p-5" aria-labelledby="operation-status-title">
          <h3 className="font-semibold text-slate-950" id="operation-status-title">현재 확인할 내용</h3>
          {operationMessages.length > 0 ? (
            <ul className="mt-3 space-y-2 text-sm leading-6 text-slate-700">
              {operationMessages.map((message) => <li key={message}>• {message}</li>)}
            </ul>
          ) : (
            <p className="mt-3 text-sm leading-6 text-slate-700">현재 확인이 필요한 내용이 없습니다.</p>
          )}
        </section>

        {application.currentStage === "INTERVIEW" && (
          <CalendarAvailabilityAction
            applicationCode={application.applicationCode}
            candidateEmail={application.candidateEmail}
            candidateName={application.candidateName}
            interviewerAssigned={application.interviewerAssigned}
            jobTitle={application.jobTitle}
          />
        )}
      </section>
    </div>
  );
}

function DetailItem({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-3.5">
      <dt className="text-xs font-semibold tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-2 text-sm text-slate-900">{children}</dd>
    </div>
  );
}
