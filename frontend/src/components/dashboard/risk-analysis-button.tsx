"use client";

import { analyzeRecruitmentRisk } from "@/lib/recruitment-risks";
import type { RecruitmentRiskResult } from "@/types/recruitment-risk";
import { useState } from "react";

type AnalysisState = "idle" | "loading" | "success" | "error";

export function RiskAnalysisButton({ applicationId }: { applicationId: string }) {
  const [analysisState, setAnalysisState] = useState<AnalysisState>("idle");
  const [analysisResult, setAnalysisResult] = useState<RecruitmentRiskResult | null>(null);

  async function handleAnalysis() {
    if (analysisState === "loading") {
      return;
    }

    setAnalysisState("loading");
    setAnalysisResult(null);

    try {
      const result = await analyzeRecruitmentRisk(applicationId);
      setAnalysisResult(result);
      setAnalysisState("success");
    } catch {
      setAnalysisState("error");
    }
  }

  return (
    <div className="flex min-w-36 flex-col items-start gap-2">
      <button
        className="rounded-lg bg-indigo-600 px-3 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
        disabled={analysisState === "loading"}
        onClick={handleAnalysis}
        type="button"
      >
        {analysisState === "loading" ? "Analyzing..." : "Analyze Risk"}
      </button>
      <p aria-live="polite" className="min-h-4 text-xs">
        {analysisState === "success" && analysisResult !== null && (
          <span className="font-medium text-emerald-700">Analysis complete</span>
        )}
        {analysisState === "error" && (
          <span className="font-medium text-rose-700">Analysis failed. Try again.</span>
        )}
      </p>
    </div>
  );
}
