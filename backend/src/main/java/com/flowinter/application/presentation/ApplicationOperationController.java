package com.flowinter.application.presentation;

import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationOperationController {

    private final ApplicationOperationQueryService applicationOperationQueryService;

    public ApplicationOperationController(ApplicationOperationQueryService applicationOperationQueryService) {
        this.applicationOperationQueryService = applicationOperationQueryService;
    }

    @GetMapping
    public List<ApplicationOperationSummary> findActiveApplications() {
        return applicationOperationQueryService.findActiveApplications();
    }
}
