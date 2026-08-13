package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationStage;

import java.util.UUID;

public record ApplicationOperationSummary(
        UUID applicationId,
        String applicationCode,
        String candidateName,
        String candidateEmail,
        String jobTitle,
        ApplicationStage currentStage,
        long hoursInCurrentStage,
        long pendingWorkItemCount,
        boolean interviewerAssigned
) {
}
