package com.flowinter.recruitmentrisk.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RecruitmentRiskResult(
        String riskLevel,
        String issueType,
        String reason,
        String recommendedAction
) {
}
