package com.flowinter.application.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecruitmentWorkPriorityResponseService {

    private final RecruitmentWorkPriorityService recruitmentWorkPriorityService;

    public RecruitmentWorkPriorityResponseService(
            RecruitmentWorkPriorityService recruitmentWorkPriorityService
    ) {
        this.recruitmentWorkPriorityService = recruitmentWorkPriorityService;
    }

    @Transactional(readOnly = true)
    public RecruitmentWorkPriorityResponse analyzeToday() {
        RecruitmentWorkPriorityAnalysis analysis = recruitmentWorkPriorityService
                .analyzeTodayWithCandidateContext();
        Map<UUID, RecruitmentWorkPriorityCandidate> candidatesByApplicationId = analysis.candidates()
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        RecruitmentWorkPriorityCandidate::applicationId,
                        Function.identity()
                ));

        List<RecruitmentWorkPriorityResponseItem> priorities = analysis.result().priorities().stream()
                .map(priority -> toResponseItem(
                        priority,
                        candidatesByApplicationId.get(priority.applicationId())
                ))
                .toList();

        return new RecruitmentWorkPriorityResponse(priorities);
    }

    private RecruitmentWorkPriorityResponseItem toResponseItem(
            RecruitmentWorkPriority priority,
            RecruitmentWorkPriorityCandidate candidate
    ) {
        if (candidate == null) {
            throw new RecruitmentWorkPriorityAnalysisException(
                    "Recruitment work priority did not match a candidate"
            );
        }

        return new RecruitmentWorkPriorityResponseItem(
                priority.applicationId(),
                candidate.candidateName(),
                candidate.jobTitle(),
                candidate.currentStage(),
                candidate.hoursInCurrentStage(),
                candidate.pendingWorkItemCount(),
                candidate.interviewerAssigned(),
                priority.reason(),
                priority.recommendedAction()
        );
    }
}
