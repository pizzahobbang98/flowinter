package com.flowinter.application.application;

import java.util.UUID;

public record RecruitmentWorkPriority(
        UUID applicationId,
        String reason,
        String recommendedAction
) {
}
