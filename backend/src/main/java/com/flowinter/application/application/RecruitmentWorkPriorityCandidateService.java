package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationStage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecruitmentWorkPriorityCandidateService {

    private static final long DELAYED_APPLICATION_THRESHOLD_HOURS = 48;

    private final ApplicationOperationQueryService applicationOperationQueryService;

    public RecruitmentWorkPriorityCandidateService(
            ApplicationOperationQueryService applicationOperationQueryService
    ) {
        this.applicationOperationQueryService = applicationOperationQueryService;
    }

    @Transactional(readOnly = true)
    public List<RecruitmentWorkPriorityCandidate> findCandidates() {
        return applicationOperationQueryService.findActiveApplications().stream()
                .filter(this::requiresAttention)
                .map(this::toCandidate)
                .toList();
    }

    private boolean requiresAttention(ApplicationOperationSummary application) {
        return application.hoursInCurrentStage() >= DELAYED_APPLICATION_THRESHOLD_HOURS
                || application.pendingWorkItemCount() > 0
                || (application.currentStage() == ApplicationStage.INTERVIEW
                && !application.interviewerAssigned());
    }

    private RecruitmentWorkPriorityCandidate toCandidate(ApplicationOperationSummary application) {
        return new RecruitmentWorkPriorityCandidate(
                application.applicationId(),
                application.candidateName(),
                application.jobTitle(),
                application.currentStage(),
                application.hoursInCurrentStage(),
                application.pendingWorkItemCount(),
                application.interviewerAssigned()
        );
    }
}
