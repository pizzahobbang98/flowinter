import type { RecruitmentRiskResult } from "@/types/recruitment-risk";

function isOptionalString(value: unknown): value is string | null {
  return value === null || typeof value === "string";
}

function isRecruitmentRiskResult(value: unknown): value is RecruitmentRiskResult {
  if (typeof value !== "object" || value === null) {
    return false;
  }

  const result = value as Record<string, unknown>;
  return (
    typeof result.riskLevel === "string" &&
    typeof result.issueType === "string" &&
    isOptionalString(result.reason) &&
    isOptionalString(result.recommendedAction)
  );
}

export async function analyzeRecruitmentRisk(applicationId: string): Promise<RecruitmentRiskResult> {
  const response = await fetch(
    `/api/applications/${encodeURIComponent(applicationId)}/recruitment-risks/analyze`,
    { method: "POST" },
  );

  if (!response.ok) {
    throw new Error("Recruitment risk analysis could not be completed.");
  }

  const payload: unknown = await response.json();
  if (!isRecruitmentRiskResult(payload)) {
    throw new Error("Recruitment risk response has an unexpected format.");
  }

  return payload;
}
