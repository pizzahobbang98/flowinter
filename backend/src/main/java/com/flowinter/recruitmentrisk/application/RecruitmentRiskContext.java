package com.flowinter.recruitmentrisk.application;

import com.flowinter.application.domain.ApplicationStage;

public record RecruitmentRiskContext(
        ApplicationStage applicationStage,
        long hoursInCurrentStage,
        long pendingWorkItemCount,
        boolean interviewerAssigned
) {
}
