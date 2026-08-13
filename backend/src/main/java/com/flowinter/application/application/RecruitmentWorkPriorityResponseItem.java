package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationStage;

import java.util.UUID;

public record RecruitmentWorkPriorityResponseItem(
        UUID applicationId,
        String candidateName,
        String jobTitle,
        ApplicationStage currentStage,
        long hoursInCurrentStage,
        long pendingWorkItemCount,
        boolean interviewerAssigned,
        String reason,
        String recommendedAction
) {
}
