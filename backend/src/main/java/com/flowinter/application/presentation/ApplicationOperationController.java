package com.flowinter.application.presentation;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.ApplicationInterviewerCandidateQueryService;
import com.flowinter.application.application.ApplicationInterviewerCandidatesResponse;
import com.flowinter.application.application.ApplicationInterviewerQueryService;
import com.flowinter.application.application.ApplicationInterviewersResponse;
import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import com.flowinter.application.application.ApplicationPendingWorkItemQueryService;
import com.flowinter.application.application.ApplicationPendingWorkItemsResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/applications")
public class ApplicationOperationController {

    private final ApplicationOperationQueryService applicationOperationQueryService;
    private final ApplicationPendingWorkItemQueryService applicationPendingWorkItemQueryService;
    private final ApplicationInterviewerCandidateQueryService applicationInterviewerCandidateQueryService;
    private final ApplicationInterviewerQueryService applicationInterviewerQueryService;

    public ApplicationOperationController(
            ApplicationOperationQueryService applicationOperationQueryService,
            ApplicationPendingWorkItemQueryService applicationPendingWorkItemQueryService,
            ApplicationInterviewerCandidateQueryService applicationInterviewerCandidateQueryService,
            ApplicationInterviewerQueryService applicationInterviewerQueryService
    ) {
        this.applicationOperationQueryService = applicationOperationQueryService;
        this.applicationPendingWorkItemQueryService = applicationPendingWorkItemQueryService;
        this.applicationInterviewerCandidateQueryService = applicationInterviewerCandidateQueryService;
        this.applicationInterviewerQueryService = applicationInterviewerQueryService;
    }

    @GetMapping
    public List<ApplicationOperationSummary> findActiveApplications() {
        return applicationOperationQueryService.findActiveApplications();
    }

    @GetMapping("/by-code/{applicationCode}")
    public ApplicationOperationSummary findApplicationByCode(@PathVariable String applicationCode) {
        return applicationOperationQueryService.findApplicationByCode(applicationCode);
    }

    @GetMapping("/{applicationId}/work-items")
    public ApplicationPendingWorkItemsResponse findPendingWorkItems(
            @PathVariable UUID applicationId
    ) {
        return applicationPendingWorkItemQueryService.findPendingWorkItems(applicationId);
    }

    @GetMapping("/{applicationId}/interviewer-candidates")
    public ApplicationInterviewerCandidatesResponse findInterviewerCandidates(
            @PathVariable UUID applicationId
    ) {
        return applicationInterviewerCandidateQueryService.findCandidates(applicationId);
    }

    @GetMapping("/{applicationId}/interviewers")
    public ApplicationInterviewersResponse findInterviewers(@PathVariable UUID applicationId) {
        return applicationInterviewerQueryService.findInterviewers(applicationId);
    }

    @ExceptionHandler(ApplicationNotFoundException.class)
    ProblemDetail handleApplicationNotFound(ApplicationNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "Application was not found."
        );
    }
}
