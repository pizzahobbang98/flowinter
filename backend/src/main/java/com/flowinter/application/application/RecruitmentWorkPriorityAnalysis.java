package com.flowinter.application.application;

import java.util.List;

public record RecruitmentWorkPriorityAnalysis(
        List<RecruitmentWorkPriorityCandidate> candidates,
        RecruitmentWorkPriorityResult result
) {
}
