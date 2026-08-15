import { StageBadge } from "@/components/dashboard/stage-badge";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import {
  getInterviewerAssignmentLabel,
  isInterviewerAssignmentRequired,
} from "@/lib/interviewer-assignment";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import { type KeyboardEvent } from "react";

export function ApplicationQueue({
  applications,
  onOpenDetail,
}: {
  applications: ApplicationOperationSummary[];
  onOpenDetail: (application: ApplicationOperationSummary) => void;
}) {
  if (applications.length === 0) {
    return (
      <section className="rounded-2xl border border-slate-200 bg-white px-6 py-16 text-center shadow-sm">
        <p className="text-lg font-semibold text-slate-900">현재 진행 중인 지원자가 없습니다.</p>
        <p className="mt-2 text-sm text-slate-500">현재 확인이 필요한 지원자가 없습니다.</p>
      </section>
    );
  }

  return (
    <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
      <div className="flex flex-col gap-1 border-b border-slate-100 px-6 py-5 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h2 className="text-lg font-semibold text-slate-950">지원자 진행 현황</h2>
          <p className="mt-1 text-sm text-slate-500">현재 채용 절차가 진행 중인 지원자 현황입니다.</p>
        </div>
        <p className="text-sm font-medium text-slate-500">{applications.length}명 진행 중</p>
      </div>
      <div className="overflow-x-auto">
        <table className="min-w-[800px] w-full border-collapse text-left">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-6 py-3 font-semibold">지원자</th>
              <th className="px-6 py-3 font-semibold">지원 직무</th>
              <th className="px-6 py-3 font-semibold">현재 단계</th>
              <th className="px-6 py-3 font-semibold">현재 단계 경과</th>
              <th className="px-6 py-3 font-semibold">미처리 업무</th>
              <th className="px-6 py-3 font-semibold">면접관</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {applications.map((application) => (
              <ApplicationQueueRow
                application={application}
                key={application.applicationId}
                onOpenDetail={onOpenDetail}
              />
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

function ApplicationQueueRow({
  application,
  onOpenDetail,
}: {
  application: ApplicationOperationSummary;
  onOpenDetail: (application: ApplicationOperationSummary) => void;
}) {
  const isDelayed = application.hoursInCurrentStage >= 48;
  const interviewerAssignmentLabel = getInterviewerAssignmentLabel(
    application.currentStage,
    application.interviewerAssigned,
  );
  const isInterviewerAssignmentNeeded = isInterviewerAssignmentRequired(
    application.currentStage,
    application.interviewerAssigned,
  );

  function handleRowKeyDown(event: KeyboardEvent<HTMLTableRowElement>) {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      onOpenDetail(application);
    }
  }

  return (
    <tr
      aria-label={`${application.candidateName} 지원자 상세 보기`}
      className="cursor-pointer hover:bg-slate-50/80 focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-indigo-600"
      onClick={() => onOpenDetail(application)}
      onKeyDown={handleRowKeyDown}
      tabIndex={0}
    >
      <td className="px-6 py-4">
        <p className="text-sm font-semibold text-slate-900">{application.candidateName}</p>
        <p className="mt-1 text-xs font-medium text-slate-500">지원번호 {application.applicationCode}</p>
      </td>
      <td className="px-6 py-4 text-sm text-slate-600">{application.jobTitle}</td>
      <td className="px-6 py-4"><StageBadge stage={application.currentStage} /></td>
      <td className="px-6 py-4">
        <div className="flex items-center gap-2 text-sm font-medium text-slate-800">
          {formatElapsedStageTime(application.hoursInCurrentStage)}
          {isDelayed && (
            <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">진행 지연</span>
          )}
        </div>
      </td>
      <td className="px-6 py-4 text-sm text-slate-700">
        {application.pendingWorkItemCount === 0 ? "없음" : `${application.pendingWorkItemCount}건`}
      </td>
      <td className="px-6 py-4">
        {interviewerAssignmentLabel !== "해당 없음" ? (
          <span className={isInterviewerAssignmentNeeded
            ? "inline-flex items-center gap-2 text-sm font-medium text-rose-700"
            : "inline-flex items-center gap-2 text-sm font-medium text-emerald-700"}
          >
            <span aria-hidden="true" className={isInterviewerAssignmentNeeded ? "h-2 w-2 rounded-full bg-rose-500" : "h-2 w-2 rounded-full bg-emerald-500"} />
            {interviewerAssignmentLabel}
          </span>
        ) : (
          <span className="text-sm text-slate-500">해당 없음</span>
        )}
      </td>
    </tr>
  );
}
