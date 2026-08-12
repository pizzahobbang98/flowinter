package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.recruitmentrisk.application.RecruitmentRiskRequest;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskResult;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recruitment-risks")
public class RecruitmentRiskController {

    private final RecruitmentRiskService recruitmentRiskService;

    public RecruitmentRiskController(RecruitmentRiskService recruitmentRiskService) {
        this.recruitmentRiskService = recruitmentRiskService;
    }

    @PostMapping("/analyze")
    public RecruitmentRiskResult analyze(@Valid @RequestBody RecruitmentRiskRequest request) {
        return recruitmentRiskService.analyze(request);
    }
}
