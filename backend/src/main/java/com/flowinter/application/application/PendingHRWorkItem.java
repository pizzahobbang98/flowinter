package com.flowinter.application.application;

import com.flowinter.application.domain.HRWorkItemStatus;

import java.util.UUID;

public record PendingHRWorkItem(
        UUID id,
        String type,
        HRWorkItemStatus status
) {
}
