"use client";

import { analyzeRecruitmentWorkPriorities } from "@/lib/recruitment-work-priorities";
import { StageBadge } from "@/components/dashboard/stage-badge";
import { WorkPriorityDetailDialog } from "@/components/dashboard/work-priority-detail-dialog";
import { formatElapsedStageTime } from "@/lib/elapsed-stage-time";
import {
  getRecruitmentWorkPriorityReason,
  getRecruitmentWorkPriorityRecommendedAction,
} from "@/lib/recruitment-work-priority-presentation";
import {
  getInterviewerAssignmentLabel,
  isInterviewerAssignmentRequired,
} from "@/lib/interviewer-assignment";
import type { RecruitmentWorkPriority } from "@/types/recruitment-work-priority";
import type { RecruitmentWorkPriorityResult } from "@/types/recruitment-work-priority";
import { useState } from "react";

type AnalysisState = "idle" | "loading" | "success" | "error";

export function WorkPriorityAnalysisAction() {
  const [analysisState, setAnalysisState] = useState<AnalysisState>("idle");
  const [analysisResult, setAnalysisResult] = useState<RecruitmentWorkPriorityResult | null>(null);
  const [selectedPriority, setSelectedPriority] = useState<RecruitmentWorkPriority | null>(null);

  async function handleAnalysis() {
    if (analysisState === "loading") {
      return;
    }

    setAnalysisState("loading");
    setAnalysisResult(null);
    setSelectedPriority(null);

    try {
      const result = await analyzeRecruitmentWorkPriorities();
      setAnalysisResult(result);
      setAnalysisState("success");
    } catch {
      setAnalysisState("error");
    }
  }

  return (
    <section className="rounded-2xl border border-slate-200 bg-white px-5 py-5 shadow-sm">
      <div className="sm:flex sm:items-center sm:justify-between sm:gap-6">
        <div>
          <h2 className="text-base font-semibold text-slate-950">오늘 업무 우선순위 분석</h2>
          <p className="mt-1 text-sm leading-6 text-slate-600">
            진행 지연, 미처리 업무, 면접관 확정 상태를 종합해 오늘 먼저 확인하면 좋은 업무를 정리합니다.
          </p>
        </div>
        <div className="mt-4 shrink-0 sm:mt-0">
          <button
            className="rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
            disabled={analysisState === "loading"}
            onClick={handleAnalysis}
            type="button"
          >
            {analysisState === "loading"
              ? "업무 우선순위 분석 중..."
              : analysisResult !== null
                ? "업무 우선순위 다시 분석"
                : "오늘 업무 우선순위 분석"}
          </button>
          <p aria-live="polite" className="mt-2 min-h-5 text-sm">
            {analysisState === "success" && analysisResult !== null && (
              <span className="font-medium text-emerald-700">분석 완료</span>
            )}
            {analysisState === "error" && (
              <span className="font-medium text-rose-700">업무 우선순위를 분석하지 못했습니다. 다시 시도해주세요.</span>
            )}
          </p>
        </div>
      </div>

      {analysisResult !== null && (
        analysisResult.priorities.length === 0 ? (
          <p className="mt-5 text-sm font-medium text-slate-700">현재 우선 확인이 필요한 채용 업무가 없습니다.</p>
        ) : (
          <WorkPriorityAnalysisResult onSelectPriority={setSelectedPriority} result={analysisResult} />
        )
      )}
      {selectedPriority !== null && (
        <WorkPriorityDetailDialog
          onClose={() => setSelectedPriority(null)}
          priority={selectedPriority}
        />
      )}
    </section>
  );
}

function WorkPriorityAnalysisResult({
  result,
  onSelectPriority,
}: {
  result: RecruitmentWorkPriorityResult;
  onSelectPriority: (priority: RecruitmentWorkPriority) => void;
}) {
  return (
    <section className="mt-6 border-t border-slate-200 pt-5" aria-labelledby="work-priority-result-title">
      <h3 className="text-lg font-semibold text-slate-950" id="work-priority-result-title">오늘 먼저 확인할 업무</h3>
      <p className="mt-1 text-sm text-slate-600">현재 채용 진행 상황을 바탕으로 우선 확인하면 좋은 업무입니다.</p>
      <ol className="mt-5 space-y-4">
        {result.priorities.map((priority, index) => (
          <WorkPriorityItem
            index={index + 1}
            key={priority.applicationId}
            onSelect={() => onSelectPriority(priority)}
            priority={priority}
          />
        ))}
      </ol>
      <p className="mt-5 border-t border-slate-200 pt-4 text-xs leading-5 text-slate-600">
        AI가 채용 진행 상황을 바탕으로 제안한 업무 확인 순서입니다. 지원자 평가나 채용 순위를 의미하지 않으며, 최종 판단은 HR 담당자가 수행합니다.
      </p>
    </section>
  );
}

function WorkPriorityItem({
  index,
  priority,
  onSelect,
}: {
  index: number;
  priority: RecruitmentWorkPriority;
  onSelect: () => void;
}) {
  const isDelayed = priority.hoursInCurrentStage >= 48;
  const interviewerAssignmentLabel = getInterviewerAssignmentLabel(
    priority.currentStage,
    priority.interviewerAssigned,
  );
  const isInterviewerAssignmentNeeded = isInterviewerAssignmentRequired(
    priority.currentStage,
    priority.interviewerAssigned,
  );

  return (
    <li>
      <button
        aria-label={`${priority.candidateName} 지원 건 상세보기`}
        className="w-full rounded-xl border border-slate-200 bg-white p-5 text-left shadow-sm transition hover:border-indigo-300 hover:shadow-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-600"
        onClick={onSelect}
        type="button"
      >
      <div className="flex items-start gap-4">
        <span aria-label={`${index}순위`} className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-sm font-bold text-indigo-700">
          {index}
        </span>
        <div className="min-w-0 flex-1">
          <h4 className="text-base font-semibold text-slate-950">{priority.candidateName}</h4>
          <p className="mt-1 text-sm text-slate-600">{priority.jobTitle}</p>
          <div className="mt-3 flex flex-wrap items-center gap-2 text-sm text-slate-700">
            <StageBadge stage={priority.currentStage} />
            <span>{formatElapsedStageTime(priority.hoursInCurrentStage)}</span>
            {isDelayed && (
              <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">진행 지연</span>
            )}
            {priority.pendingWorkItemCount > 0 && (
              <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-700">
                미처리 업무 {priority.pendingWorkItemCount}건
              </span>
            )}
            {interviewerAssignmentLabel !== "해당 없음" && (
              <span className={isInterviewerAssignmentNeeded
                ? "rounded-full bg-rose-100 px-2 py-0.5 text-xs font-semibold text-rose-700"
                : "rounded-full bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-700"}
              >
                {interviewerAssignmentLabel}
              </span>
            )}
          </div>
          <div className="mt-5 grid gap-4 md:grid-cols-2">
            <div className="rounded-lg bg-slate-50 p-4">
              <h5 className="text-xs font-semibold tracking-wide text-slate-600">확인이 필요한 이유</h5>
              <p className="mt-2 text-sm leading-6 text-slate-700">{getRecruitmentWorkPriorityReason(priority)}</p>
            </div>
            <div className="rounded-lg bg-slate-50 p-4">
              <h5 className="text-xs font-semibold tracking-wide text-slate-700">권장 조치</h5>
              <p className="mt-2 text-sm leading-6 text-slate-700">{getRecruitmentWorkPriorityRecommendedAction(priority)}</p>
            </div>
          </div>
        </div>
      </div>
      </button>
    </li>
  );
}
