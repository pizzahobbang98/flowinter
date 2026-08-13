"use client";

import { RecruitmentRiskCard } from "@/components/dashboard/recruitment-risk-card";
import { StageBadge } from "@/components/dashboard/stage-badge";
import { analyzeRecruitmentRisk } from "@/lib/recruitment-risks";
import type { ApplicationOperationSummary } from "@/types/application-operation";
import type { RecruitmentRiskResult } from "@/types/recruitment-risk";
import { type KeyboardEvent, type MouseEvent, useState } from "react";

type AnalysisState = "idle" | "loading" | "success" | "error";

function AssignmentStatus({ assigned }: { assigned: boolean }) {
  return assigned ? (
    <span className="inline-flex items-center gap-2 text-sm font-medium text-emerald-700">
      <span aria-hidden="true" className="h-2 w-2 rounded-full bg-emerald-500" />
      배정 완료
    </span>
  ) : (
    <span className="inline-flex items-center gap-2 text-sm font-medium text-rose-700">
      <span aria-hidden="true" className="h-2 w-2 rounded-full bg-rose-500" />
      미배정
    </span>
  );
}

export function RiskAnalysisAction({
  application,
  onOpenDetail,
}: {
  application: ApplicationOperationSummary;
  onOpenDetail: (application: ApplicationOperationSummary) => void;
}) {
  const [analysisState, setAnalysisState] = useState<AnalysisState>("idle");
  const [analysisResult, setAnalysisResult] = useState<RecruitmentRiskResult | null>(null);
  const isDelayed = application.hoursInCurrentStage >= 48;

  async function handleAnalysis(event: MouseEvent<HTMLButtonElement>) {
    event.stopPropagation();

    if (analysisState === "loading") {
      return;
    }

    setAnalysisState("loading");
    setAnalysisResult(null);

    try {
      const result = await analyzeRecruitmentRisk(application.applicationId);
      setAnalysisResult(result);
      setAnalysisState("success");
    } catch {
      setAnalysisState("error");
    }
  }

  function handleRowKeyDown(event: KeyboardEvent<HTMLTableRowElement>) {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      onOpenDetail(application);
    }
  }

  return (
    <>
      <tr
        aria-label={`${application.candidateName} 지원자 상세 보기`}
        className="cursor-pointer hover:bg-slate-50/80 focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-indigo-600"
        onClick={() => onOpenDetail(application)}
        onKeyDown={handleRowKeyDown}
        tabIndex={0}
      >
        <td className="px-6 py-4 text-sm font-semibold text-slate-900">{application.candidateName}</td>
        <td className="px-6 py-4 text-sm text-slate-600">{application.jobTitle}</td>
        <td className="px-6 py-4"><StageBadge stage={application.currentStage} /></td>
        <td className="px-6 py-4">
          <div className="flex items-center gap-2 text-sm font-medium text-slate-800">
            {application.hoursInCurrentStage}시간
            {isDelayed && (
              <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">
                지연
              </span>
            )}
          </div>
        </td>
        <td className="px-6 py-4 text-sm text-slate-700">
          {application.pendingWorkItemCount === 0
            ? "처리 대기 없음"
            : `${application.pendingWorkItemCount}건 대기`}
        </td>
        <td className="px-6 py-4"><AssignmentStatus assigned={application.interviewerAssigned} /></td>
        <td className="px-6 py-4">
          <div className="flex min-w-36 flex-col items-start gap-2">
            <button
              className="rounded-lg bg-indigo-600 px-3 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
              disabled={analysisState === "loading"}
              onClick={handleAnalysis}
              onKeyDown={(event) => event.stopPropagation()}
              type="button"
            >
              {analysisState === "loading"
                ? "분석 중..."
                : analysisResult !== null
                  ? "다시 분석"
                  : "운영 리스크 분석"}
            </button>
            <p aria-live="polite" className="min-h-4 text-xs">
              {analysisState === "success" && analysisResult !== null && (
                <span className="font-medium text-emerald-700">분석 완료</span>
              )}
              {analysisState === "error" && (
                <span className="font-medium text-rose-700">분석에 실패했습니다. 다시 시도해주세요.</span>
              )}
            </p>
          </div>
        </td>
      </tr>
      {analysisResult !== null && (
        <tr className="bg-slate-50">
          <td className="px-6 pb-5 pt-1" colSpan={7}>
            <RecruitmentRiskCard application={application} result={analysisResult} />
          </td>
        </tr>
      )}
    </>
  );
}
