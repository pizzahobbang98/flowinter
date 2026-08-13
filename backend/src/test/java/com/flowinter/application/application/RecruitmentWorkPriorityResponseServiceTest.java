package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationStage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecruitmentWorkPriorityResponseServiceTest {

    private final RecruitmentWorkPriorityService recruitmentWorkPriorityService = mock(
            RecruitmentWorkPriorityService.class
    );
    private final RecruitmentWorkPriorityResponseService responseService =
            new RecruitmentWorkPriorityResponseService(recruitmentWorkPriorityService);

    @Test
    void joinsActualCandidateContextInTheAiPriorityOrder() {
        UUID applicationA = UUID.randomUUID();
        UUID applicationB = UUID.randomUUID();
        RecruitmentWorkPriorityCandidate candidateA = new RecruitmentWorkPriorityCandidate(
                applicationA,
                "김지원",
                "Backend Engineer",
                ApplicationStage.INTERVIEW,
                73,
                3,
                false
        );
        RecruitmentWorkPriorityCandidate candidateB = new RecruitmentWorkPriorityCandidate(
                applicationB,
                "이서연",
                "Product Manager",
                ApplicationStage.DECISION,
                12,
                1,
                true
        );
        when(recruitmentWorkPriorityService.analyzeTodayWithCandidateContext()).thenReturn(
                new RecruitmentWorkPriorityAnalysis(
                        List.of(candidateA, candidateB),
                        new RecruitmentWorkPriorityResult(List.of(
                                new RecruitmentWorkPriority(
                                        applicationB,
                                        "결정 단계에 미처리 HR 업무가 남아 있습니다.",
                                        "남은 승인 업무를 확인하세요."
                                ),
                                new RecruitmentWorkPriority(
                                        applicationA,
                                        "면접 단계에서 장시간 경과했고 여러 업무가 남아 있습니다.",
                                        "면접관 배정과 남은 업무를 확인하세요."
                                )
                        ))
                )
        );

        RecruitmentWorkPriorityResponse response = responseService.analyzeToday();

        assertThat(response.priorities())
                .extracting(RecruitmentWorkPriorityResponseItem::applicationId)
                .containsExactly(applicationB, applicationA);
        assertThat(response.priorities().getFirst())
                .isEqualTo(new RecruitmentWorkPriorityResponseItem(
                        applicationB,
                        "이서연",
                        "Product Manager",
                        ApplicationStage.DECISION,
                        12,
                        1,
                        true,
                        "결정 단계에 미처리 HR 업무가 남아 있습니다.",
                        "남은 승인 업무를 확인하세요."
                ));
    }
}
