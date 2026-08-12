package com.flowinter.recruitmentrisk.application;

public record RecruitmentRiskRequest(
        String applicationStage,
        Integer hoursInCurrentStage,
        Integer pendingWorkItemCount,
        Boolean interviewerAssigned
) {
}
