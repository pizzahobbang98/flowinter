package com.flowinter.application.presentation;

import com.flowinter.application.application.RecruitmentWorkPriorityResponse;
import com.flowinter.application.application.RecruitmentWorkPriorityResponseService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recruitment-work-priorities")
public class RecruitmentWorkPriorityController {

    private final RecruitmentWorkPriorityResponseService recruitmentWorkPriorityResponseService;

    public RecruitmentWorkPriorityController(
            RecruitmentWorkPriorityResponseService recruitmentWorkPriorityResponseService
    ) {
        this.recruitmentWorkPriorityResponseService = recruitmentWorkPriorityResponseService;
    }

    @PostMapping("/analyze")
    public RecruitmentWorkPriorityResponse analyzeToday() {
        return recruitmentWorkPriorityResponseService.analyzeToday();
    }
}
