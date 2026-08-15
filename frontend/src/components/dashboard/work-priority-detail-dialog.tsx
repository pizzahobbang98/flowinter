"use client";

import { StageBadge } from "@/components/dashboard/stage-badge";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import {
  getRecruitmentWorkPriorityReason,
  getRecruitmentWorkPriorityRecommendedAction,
} from "@/lib/recruitment-work-priority-presentation";
import {
  getInterviewerAssignmentLabel,
  isInterviewerAssignmentRequired,
} from "@/lib/interviewer-assignment";
import { getInterviewerCandidates } from "@/lib/interviewer-candidates";
import { getPendingHRWorkItems } from "@/lib/pending-hr-work-items";
import type { RecruitmentWorkPriority } from "@/types/recruitment-work-priority";
import type { InterviewerCandidatesResponse } from "@/types/interviewer-candidate";
import type { PendingHRWorkItem } from "@/types/pending-hr-work-item";
import { useEffect, useState } from "react";

type WorkItemsState = "loading" | "success" | "error";
type InterviewerCandidatesState = "loading" | "success" | "error";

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

function getWorkItemLabel(type: string): string {
  return workItemLabels[type] ?? "확인 필요 업무";
}

export function WorkPriorityDetailDialog({
  priority,
  onClose,
}: {
  priority: RecruitmentWorkPriority;
  onClose: () => void;
}) {
  const [workItemsState, setWorkItemsState] = useState<WorkItemsState>("loading");
  const [workItems, setWorkItems] = useState<PendingHRWorkItem[]>([]);
  const [interviewerCandidatesState, setInterviewerCandidatesState] = useState<InterviewerCandidatesState>("loading");
  const [interviewerCandidates, setInterviewerCandidates] = useState<InterviewerCandidatesResponse | null>(null);
  const isDelayed = priority.hoursInCurrentStage >= 48;
  const interviewerAssignmentLabel = getInterviewerAssignmentLabel(
    priority.currentStage,
    priority.interviewerAssigned,
  );
  const shouldShowInterviewerCandidates = isInterviewerAssignmentRequired(
    priority.currentStage,
    priority.interviewerAssigned,
  );

  useEffect(() => {
    let isCurrent = true;

    async function loadWorkItems() {
      setWorkItemsState("loading");
      try {
        const response = await getPendingHRWorkItems(priority.applicationId);
        if (!isCurrent) {
          return;
        }
        setWorkItems(response.workItems);
        setWorkItemsState("success");
      } catch {
        if (isCurrent) {
          setWorkItemsState("error");
        }
      }
    }

    void loadWorkItems();
    return () => {
      isCurrent = false;
    };
  }, [priority.applicationId]);

  useEffect(() => {
    if (!shouldShowInterviewerCandidates) {
      return;
    }

    let isCurrent = true;

    async function loadInterviewerCandidates() {
      setInterviewerCandidatesState("loading");
      try {
        const response = await getInterviewerCandidates(priority.applicationId);
        if (!isCurrent) {
          return;
        }
        setInterviewerCandidates(response);
        setInterviewerCandidatesState("success");
      } catch {
        if (isCurrent) {
          setInterviewerCandidatesState("error");
        }
      }
    }

    void loadInterviewerCandidates();
    return () => {
      isCurrent = false;
    };
  }, [priority.applicationId, shouldShowInterviewerCandidates]);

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
        aria-labelledby="work-priority-detail-title"
        aria-modal="true"
        className="max-h-[calc(100vh-2rem)] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl sm:max-h-[90vh]"
        onClick={(event) => event.stopPropagation()}
        role="dialog"
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-sm font-semibold tracking-[0.08em] text-indigo-700">우선 확인 업무</p>
            <h2 className="mt-1 text-2xl font-bold text-slate-950" id="work-priority-detail-title">{priority.candidateName}</h2>
            <p className="mt-1 text-sm font-medium text-slate-700">{priority.jobTitle}</p>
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

        <dl className="mt-7 grid gap-4 sm:grid-cols-2">
          <DetailItem label="현재 단계"><StageBadge stage={priority.currentStage} /></DetailItem>
          <DetailItem label="단계 경과">{formatElapsedStageTime(priority.hoursInCurrentStage)}</DetailItem>
          <DetailItem label="진행 상태">
            <span className={isDelayed ? "font-semibold text-amber-800" : "font-semibold text-emerald-700"}>
              {isDelayed ? "진행 지연" : "정상 진행"}
            </span>
          </DetailItem>
          <DetailItem label="면접관 상태">{interviewerAssignmentLabel}</DetailItem>
        </dl>

        {shouldShowInterviewerCandidates && (
          <section className="mt-7 rounded-xl border border-slate-200 bg-slate-50 p-5" aria-labelledby="interviewer-candidates-title">
            <h3 className="font-semibold text-slate-950" id="interviewer-candidates-title">면접관 확정</h3>
            {interviewerCandidatesState === "loading" && (
              <p className="mt-3 text-sm leading-6 text-slate-700">면접 가능한 인원을 불러오는 중...</p>
            )}
            {interviewerCandidatesState === "error" && (
              <p className="mt-3 text-sm leading-6 text-rose-700">면접 가능한 인원을 불러오지 못했습니다.</p>
            )}
            {interviewerCandidatesState === "success" && interviewerCandidates !== null && (
              <>
                <div className="mt-4 rounded-lg bg-white/80 p-4">
                  <p className="text-xs font-semibold tracking-wide text-slate-500">관련 팀</p>
                  <p className="mt-1 text-sm font-semibold text-slate-900">{interviewerCandidates.team.name}</p>
                </div>
                <div className="mt-5">
                  <h4 className="text-sm font-semibold text-slate-900">면접 가능 인원</h4>
                  {interviewerCandidates.interviewers.length === 0 ? (
                    <p className="mt-3 text-sm leading-6 text-slate-700">현재 면접 가능한 인원이 등록되어 있지 않습니다.</p>
                  ) : (
                    <ul className="mt-3 space-y-3">
                      {interviewerCandidates.interviewers.map((interviewer) => (
                        <li className="rounded-lg bg-white/80 p-4" key={interviewer.id}>
                          <p className="text-sm font-semibold text-slate-950">{interviewer.name}</p>
                          <p className="mt-1 text-sm text-slate-700">{interviewer.roleTitle}</p>
                          <p className="mt-1 text-sm text-slate-600">{interviewer.email}</p>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
                <button
                  className="mt-5 rounded-lg bg-indigo-200 px-4 py-2.5 text-sm font-semibold text-indigo-700"
                  disabled
                  title="면접관 참여 요청은 다음 단계에서 제공됩니다."
                  type="button"
                >
                  면접관 참여 요청
                </button>
              </>
            )}
          </section>
        )}

        <section className="mt-7 grid gap-4 md:grid-cols-2" aria-label="우선 확인 근거">
          <div className="rounded-xl bg-slate-50 p-5">
            <h3 className="text-sm font-semibold text-slate-950">확인이 필요한 이유</h3>
            <p className="mt-2 text-sm leading-6 text-slate-700">{getRecruitmentWorkPriorityReason(priority)}</p>
          </div>
          <div className="rounded-xl bg-slate-50 p-5">
            <h3 className="text-sm font-semibold text-slate-800">권장 조치</h3>
            <p className="mt-2 text-sm leading-6 text-slate-700">{getRecruitmentWorkPriorityRecommendedAction(priority)}</p>
          </div>
        </section>

        <section className="mt-7 rounded-xl border border-slate-200 p-5" aria-labelledby="pending-work-items-title">
          <div className="flex items-center justify-between gap-4">
            <h3 className="font-semibold text-slate-950" id="pending-work-items-title">미처리 업무</h3>
            <span className="text-sm font-semibold text-slate-700">{priority.pendingWorkItemCount}건</span>
          </div>
          {workItemsState === "loading" && (
            <p className="mt-3 text-sm leading-6 text-slate-700">미처리 업무를 불러오는 중입니다.</p>
          )}
          {workItemsState === "error" && (
            <p className="mt-3 text-sm leading-6 text-rose-700">미처리 업무를 불러오지 못했습니다. 다시 시도해 주세요.</p>
          )}
          {workItemsState === "success" && workItems.length === 0 && (
            <p className="mt-3 text-sm leading-6 text-slate-700">현재 미처리 업무가 없습니다.</p>
          )}
          {workItemsState === "success" && workItems.length > 0 && (
            <ul className="mt-4 space-y-3">
              {workItems.map((workItem) => (
                <li className="flex items-center justify-between gap-4 rounded-lg bg-slate-50 px-4 py-3" key={workItem.id}>
                  <span className="text-sm font-medium text-slate-900">{getWorkItemLabel(workItem.type)}</span>
                  <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">미처리</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </section>
    </div>
  );
}

function DetailItem({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="rounded-xl border border-slate-200 p-4">
      <dt className="text-xs font-semibold tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-2 text-sm text-slate-900">{children}</dd>
    </div>
  );
}
