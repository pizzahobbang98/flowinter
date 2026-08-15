"use client";

import { StageBadge } from "@/components/dashboard/stage-badge";
import type { SummaryKind } from "@/components/dashboard/summary-cards";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import {
  getInterviewerAssignmentLabel,
  isInterviewerAssignmentRequired,
} from "@/lib/interviewer-assignment";
import { getPendingHRWorkItems } from "@/lib/pending-hr-work-items";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import type { PendingHRWorkItem } from "@/types/pending-hr-work-item";
import { useEffect, useState } from "react";

type PendingWorkDetailsState = "loading" | "success" | "error";
type PendingWorkDetail = {
  application: ApplicationOperationSummary;
  workItem: PendingHRWorkItem;
};

const dialogCopy: Record<SummaryKind, { title: string; description: string; empty: string }> = {
  active: {
    title: "진행 중 지원자",
    description: "현재 채용 절차가 진행 중인 전체 지원자입니다.",
    empty: "현재 진행 중인 지원자가 없습니다.",
  },
  delayed: {
    title: "진행 지연 지원자",
    description: "현재 단계가 2일 이상 진행 중인 지원자입니다.",
    empty: "현재 진행이 지연된 지원자가 없습니다.",
  },
  pendingWork: {
    title: "미처리 업무",
    description: "아직 처리하지 않은 HR 업무를 지원자별로 확인합니다.",
    empty: "현재 미처리 업무가 없습니다.",
  },
  interviewerConfirmation: {
    title: "면접관 확정 필요",
    description: "면접관 확정 후 면접 일정 조율이 필요한 지원자입니다.",
    empty: "현재 면접관 확정이 필요한 지원자가 없습니다.",
  },
};

const workItemLabels: Record<string, string> = {
  "interviewer assignment": "면접관 확정",
  "schedule confirmation": "면접 일정 확인",
  "feedback follow-up": "면접 피드백 확인",
  "resume review": "이력서 검토",
  "decision approval": "최종 결정 승인 확인",
  "portfolio review": "포트폴리오 검토",
  "technical profile check": "기술 프로필 확인",
  "interview feedback request": "면접 피드백 요청",
  "skills matrix review": "면접 평가표 확인",
  "interview guide preparation": "면접 안내 준비",
  "reference check": "추천인 확인",
  "offer review": "처우 제안 검토",
  "result notification": "결과 안내",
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
  const [pendingWorkDetailsState, setPendingWorkDetailsState] = useState<PendingWorkDetailsState>("loading");
  const [pendingWorkDetails, setPendingWorkDetails] = useState<PendingWorkDetail[]>([]);
  const copy = dialogCopy[summaryKind];
  const pendingWorkItemTotal = applications.reduce(
    (total, application) => total + application.pendingWorkItemCount,
    0,
  );

  useEffect(() => {
    if (summaryKind !== "pendingWork") {
      return;
    }

    let isCurrent = true;

    async function loadPendingWorkDetails() {
      setPendingWorkDetailsState("loading");
      try {
        const details = await Promise.all(applications.map(async (application) => {
          const response = await getPendingHRWorkItems(application.applicationId);
          return response.workItems.map((workItem) => ({ application, workItem }));
        }));

        if (isCurrent) {
          setPendingWorkDetails(details.flat());
          setPendingWorkDetailsState("success");
        }
      } catch {
        if (isCurrent) {
          setPendingWorkDetailsState("error");
        }
      }
    }

    void loadPendingWorkDetails();
    return () => {
      isCurrent = false;
    };
  }, [applications, summaryKind]);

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
        aria-labelledby="summary-detail-title"
        aria-modal="true"
        className="max-h-[calc(100vh-2rem)] w-full max-w-4xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl sm:max-h-[90vh] sm:p-7"
        onClick={(event) => event.stopPropagation()}
        role="dialog"
      >
        <div className="flex items-start justify-between gap-4 border-b border-slate-100 pb-5">
          <div>
            <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">채용 현황 상세</p>
            <h2 className="mt-1 text-2xl font-bold text-slate-950" id="summary-detail-title">{copy.title}</h2>
            <p className="mt-2 text-sm leading-6 text-slate-600">
              {summaryKind === "pendingWork"
                ? `총 ${pendingWorkItemTotal}건의 미처리 업무가 있습니다.`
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
          <p className="mt-7 rounded-xl border border-slate-200 bg-slate-50 px-5 py-10 text-center text-sm text-slate-600">{copy.empty}</p>
        ) : (
          <SummaryDetailContent
            applications={applications}
            onSelectApplication={onSelectApplication}
            pendingWorkDetails={pendingWorkDetails}
            pendingWorkDetailsState={pendingWorkDetailsState}
            summaryKind={summaryKind}
          />
        )}
      </section>
    </div>
  );
}

function SummaryDetailContent({
  applications,
  onSelectApplication,
  pendingWorkDetails,
  pendingWorkDetailsState,
  summaryKind,
}: {
  applications: ApplicationOperationSummary[];
  onSelectApplication: (application: ApplicationOperationSummary) => void;
  pendingWorkDetails: PendingWorkDetail[];
  pendingWorkDetailsState: PendingWorkDetailsState;
  summaryKind: SummaryKind;
}) {
  switch (summaryKind) {
    case "active":
      return <ActiveApplicationList applications={applications} onSelectApplication={onSelectApplication} />;
    case "delayed":
      return <DelayedApplicationList applications={applications} onSelectApplication={onSelectApplication} />;
    case "pendingWork":
      return (
        <PendingWorkList
          details={pendingWorkDetails}
          onSelectApplication={onSelectApplication}
          state={pendingWorkDetailsState}
        />
      );
    case "interviewerConfirmation":
      return <InterviewerConfirmationList applications={applications} onSelectApplication={onSelectApplication} />;
  }
}

function ActiveApplicationList({
  applications,
  onSelectApplication,
}: {
  applications: ApplicationOperationSummary[];
  onSelectApplication: (application: ApplicationOperationSummary) => void;
}) {
  return (
    <div className="mt-6 overflow-x-auto rounded-xl border border-slate-200">
      <table className="min-w-[760px] w-full text-left text-sm">
        <thead className="bg-slate-50 text-xs tracking-wide text-slate-500">
          <tr>
            <th className="px-5 py-3 font-semibold">지원자</th>
            <th className="px-5 py-3 font-semibold">지원 직무</th>
            <th className="px-5 py-3 font-semibold">현재 단계</th>
            <th className="px-5 py-3 font-semibold">경과 기간</th>
            <th className="px-5 py-3 font-semibold">면접관 상태</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {applications.map((application) => (
            <tr className="hover:bg-slate-50" key={application.applicationId}>
              <td className="px-5 py-4">
                <button
                  className="font-semibold text-slate-900 hover:text-indigo-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
                  onClick={() => onSelectApplication(application)}
                  type="button"
                >
                  {application.candidateName}
                </button>
              </td>
              <td className="px-5 py-4 text-slate-600">{application.jobTitle}</td>
              <td className="px-5 py-4"><StageBadge stage={application.currentStage} /></td>
              <td className="px-5 py-4 text-slate-700">{formatElapsedStageTime(application.hoursInCurrentStage)}</td>
              <td className="px-5 py-4"><InterviewerAssignmentStatus application={application} /></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function DelayedApplicationList({
  applications,
  onSelectApplication,
}: {
  applications: ApplicationOperationSummary[];
  onSelectApplication: (application: ApplicationOperationSummary) => void;
}) {
  return (
    <div className="mt-6 overflow-x-auto rounded-xl border border-slate-200">
      <table className="min-w-[860px] w-full text-left text-sm">
        <thead className="bg-slate-50 text-xs tracking-wide text-slate-500">
          <tr>
            <th className="px-5 py-3 font-semibold">지원자</th>
            <th className="px-5 py-3 font-semibold">지원 직무</th>
            <th className="px-5 py-3 font-semibold">현재 단계</th>
            <th className="px-5 py-3 font-semibold">경과 기간</th>
            <th className="px-5 py-3 font-semibold">미처리 업무</th>
            <th className="px-5 py-3 font-semibold">면접관 상태</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {applications.map((application) => (
            <tr className="hover:bg-slate-50" key={application.applicationId}>
              <td className="px-5 py-4">
                <button
                  className="font-semibold text-slate-900 hover:text-indigo-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
                  onClick={() => onSelectApplication(application)}
                  type="button"
                >
                  {application.candidateName}
                </button>
              </td>
              <td className="px-5 py-4 text-slate-600">{application.jobTitle}</td>
              <td className="px-5 py-4"><StageBadge stage={application.currentStage} /></td>
              <td className="px-5 py-4 font-medium text-amber-800">{formatElapsedStageTime(application.hoursInCurrentStage)}</td>
              <td className="px-5 py-4 text-slate-700">{application.pendingWorkItemCount === 0 ? "없음" : `${application.pendingWorkItemCount}건`}</td>
              <td className="px-5 py-4"><InterviewerAssignmentStatus application={application} /></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function PendingWorkList({
  details,
  onSelectApplication,
  state,
}: {
  details: PendingWorkDetail[];
  onSelectApplication: (application: ApplicationOperationSummary) => void;
  state: PendingWorkDetailsState;
}) {
  if (state === "loading") {
    return <p className="mt-7 text-sm text-slate-700">미처리 업무를 불러오는 중입니다.</p>;
  }

  if (state === "error") {
    return <p className="mt-7 text-sm text-rose-700">미처리 업무 상세를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.</p>;
  }

  if (details.length === 0) {
    return <p className="mt-7 text-sm text-slate-700">현재 미처리 업무가 없습니다.</p>;
  }

  return (
    <div className="mt-6 overflow-x-auto rounded-xl border border-slate-200">
      <table className="min-w-[760px] w-full text-left text-sm">
        <thead className="bg-slate-50 text-xs tracking-wide text-slate-500">
          <tr>
            <th className="px-5 py-3 font-semibold">업무</th>
            <th className="px-5 py-3 font-semibold">관련 지원자</th>
            <th className="px-5 py-3 font-semibold">현재 단계</th>
            <th className="px-5 py-3 font-semibold">상태</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {details.map(({ application, workItem }) => (
            <tr className="hover:bg-slate-50" key={workItem.id}>
              <td className="px-5 py-4 font-medium text-slate-900">{getWorkItemLabel(workItem.type)}</td>
              <td className="px-5 py-4">
                <button
                  className="font-semibold text-slate-900 hover:text-indigo-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
                  onClick={() => onSelectApplication(application)}
                  type="button"
                >
                  {application.candidateName}
                </button>
              </td>
              <td className="px-5 py-4"><StageBadge stage={application.currentStage} /></td>
              <td className="px-5 py-4"><span className="rounded-full bg-amber-100 px-2 py-1 text-xs font-semibold text-amber-800">처리 필요</span></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function InterviewerConfirmationList({
  applications,
  onSelectApplication,
}: {
  applications: ApplicationOperationSummary[];
  onSelectApplication: (application: ApplicationOperationSummary) => void;
}) {
  return (
    <ul className="mt-6 space-y-3">
      {applications.map((application) => (
        <li className="rounded-xl border border-rose-100 bg-rose-50/40 p-5" key={application.applicationId}>
          <ApplicationSummaryHeader application={application} onSelectApplication={onSelectApplication} />
          <div className="mt-4 grid gap-3 md:grid-cols-2">
            <DetailPanel title="확인이 필요한 이유">
              면접 단계이지만 면접관이 아직 확정되지 않았습니다.
            </DetailPanel>
            <DetailPanel title="권장 조치" tone="indigo">
              면접관을 확정한 후 지원자와의 면접 일정을 조율해 주세요.
            </DetailPanel>
          </div>
        </li>
      ))}
    </ul>
  );
}

function ApplicationSummaryHeader({
  application,
  onSelectApplication,
}: {
  application: ApplicationOperationSummary;
  onSelectApplication: (application: ApplicationOperationSummary) => void;
}) {
  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
      <div>
        <button
          className="text-left text-base font-semibold text-slate-950 hover:text-indigo-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
          onClick={() => onSelectApplication(application)}
          type="button"
        >
          {application.candidateName}
        </button>
        <p className="mt-1 text-sm text-slate-600">{application.jobTitle}</p>
      </div>
      <div className="flex flex-wrap items-center gap-2 text-sm text-slate-700">
        <StageBadge stage={application.currentStage} />
        <span>{formatElapsedStageTime(application.hoursInCurrentStage)}</span>
        <InterviewerAssignmentStatus application={application} />
      </div>
    </div>
  );
}

function InterviewerAssignmentStatus({ application }: { application: ApplicationOperationSummary }) {
  const label = getInterviewerAssignmentLabel(application.currentStage, application.interviewerAssigned);
  const requiresConfirmation = isInterviewerAssignmentRequired(
    application.currentStage,
    application.interviewerAssigned,
  );

  if (label === "해당 없음") {
    return <span className="text-slate-500">해당 없음</span>;
  }

  return (
    <span className={requiresConfirmation ? "font-medium text-rose-700" : "font-medium text-emerald-700"}>
      {label}
    </span>
  );
}

function DetailPanel({
  children,
  title,
  tone = "slate",
}: {
  children: React.ReactNode;
  title: string;
  tone?: "slate" | "indigo";
}) {
  const toneStyles = tone === "indigo" ? "bg-indigo-50/60" : "bg-slate-50";

  return (
    <div className={`rounded-lg p-4 text-sm leading-6 text-slate-700 ${toneStyles}`}>
      <h3 className="text-xs font-semibold tracking-wide text-slate-700">{title}</h3>
      <div className="mt-2">{children}</div>
    </div>
  );
}

function getWorkItemLabel(type: string): string {
  return workItemLabels[type] ?? "확인 필요 업무";
}
