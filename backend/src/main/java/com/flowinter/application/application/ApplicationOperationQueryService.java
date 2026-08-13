package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApplicationOperationQueryService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final HRWorkItemService hrWorkItemService;
    private final InterviewerAssignmentService interviewerAssignmentService;

    public ApplicationOperationQueryService(
            ApplicationRepository applicationRepository,
            ApplicationService applicationService,
            HRWorkItemService hrWorkItemService,
            InterviewerAssignmentService interviewerAssignmentService
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
        this.hrWorkItemService = hrWorkItemService;
        this.interviewerAssignmentService = interviewerAssignmentService;
    }

    @Transactional(readOnly = true)
    public List<ApplicationOperationSummary> findActiveApplications() {
        return applicationRepository.findByCurrentStageInOrderByCreatedAtAscIdAsc(
                        ApplicationStage.activeStages()
                ).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationOperationSummary findApplicationByCode(String applicationCode) {
        return toSummary(applicationRepository.findByApplicationCode(applicationCode)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationCode)));
    }

    private ApplicationOperationSummary toSummary(Application application) {
        return new ApplicationOperationSummary(
                application.getId(),
                application.getApplicationCode(),
                application.getCandidate().getName(),
                application.getCandidate().getEmail(),
                application.getJob().getTitle(),
                application.getCurrentStage(),
                applicationService.calculateHoursInCurrentStage(application),
                hrWorkItemService.countPending(application),
                interviewerAssignmentService.isAssigned(application)
        );
    }
}
