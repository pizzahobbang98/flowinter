package com.flowinter.recruitmentrisk.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record RecruitmentRiskRequest(
        @NotBlank String applicationStage,
        @NotNull @PositiveOrZero Integer hoursInCurrentStage,
        @NotNull @PositiveOrZero Integer pendingWorkItemCount,
        @NotNull Boolean interviewerAssigned
) {
}
