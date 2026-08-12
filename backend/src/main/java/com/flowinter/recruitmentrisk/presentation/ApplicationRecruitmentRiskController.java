package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.recruitmentrisk.application.RecruitmentRiskResult;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/applications/{applicationId}/recruitment-risks")
public class ApplicationRecruitmentRiskController {

    private final RecruitmentRiskService recruitmentRiskService;

    public ApplicationRecruitmentRiskController(RecruitmentRiskService recruitmentRiskService) {
        this.recruitmentRiskService = recruitmentRiskService;
    }

    @PostMapping("/analyze")
    public RecruitmentRiskResult analyze(@PathVariable UUID applicationId) {
        return recruitmentRiskService.analyze(applicationId);
    }
}
