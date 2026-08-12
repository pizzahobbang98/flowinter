package com.flowinter.recruitmentrisk.application;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.ApplicationService;
import com.flowinter.application.application.HRWorkItemService;
import com.flowinter.application.application.InterviewerAssignmentService;
import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RecruitmentRiskContextService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final HRWorkItemService hrWorkItemService;
    private final InterviewerAssignmentService interviewerAssignmentService;

    public RecruitmentRiskContextService(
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
    public RecruitmentRiskContext build(UUID applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return new RecruitmentRiskContext(
                application.getCurrentStage(),
                applicationService.calculateHoursInCurrentStage(applicationId),
                hrWorkItemService.countPending(applicationId),
                interviewerAssignmentService.isAssigned(applicationId)
        );
    }
}
