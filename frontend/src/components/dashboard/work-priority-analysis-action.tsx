"use client";

import { analyzeRecruitmentWorkPriorities } from "@/lib/recruitment-work-priorities";
import type { RecruitmentWorkPriorityResult } from "@/types/recruitment-work-priority";
import { useState } from "react";

type AnalysisState = "idle" | "loading" | "success" | "error";

export function WorkPriorityAnalysisAction() {
  const [analysisState, setAnalysisState] = useState<AnalysisState>("idle");
  const [analysisResult, setAnalysisResult] = useState<RecruitmentWorkPriorityResult | null>(null);

  async function handleAnalysis() {
    if (analysisState === "loading") {
      return;
    }

    setAnalysisState("loading");
    setAnalysisResult(null);

    try {
      const result = await analyzeRecruitmentWorkPriorities();
      setAnalysisResult(result);
      setAnalysisState("success");
    } catch {
      setAnalysisState("error");
    }
  }

  return (
    <section className="rounded-2xl border border-indigo-100 bg-indigo-50/50 px-5 py-5 shadow-sm sm:flex sm:items-center sm:justify-between sm:gap-6">
      <div>
        <h2 className="text-base font-semibold text-slate-950">오늘 업무 우선순위 분석</h2>
        <p className="mt-1 text-sm leading-6 text-slate-600">
          진행 지연, 미처리 HR 업무, 면접관 배정 상태를 종합해 오늘 먼저 확인하면 좋은 업무를 정리합니다.
        </p>
      </div>
      <div className="mt-4 shrink-0 sm:mt-0">
        <button
          className="rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
          disabled={analysisState === "loading"}
          onClick={handleAnalysis}
          type="button"
        >
          {analysisState === "loading" ? "업무 우선순위 분석 중..." : "오늘 업무 우선순위 분석"}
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
    </section>
  );
}
