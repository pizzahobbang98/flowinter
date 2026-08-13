package com.flowinter.application.presentation;

import com.flowinter.application.application.RecruitmentWorkPriorityAnalysisException;
import com.flowinter.application.application.RecruitmentWorkPriorityResponse;
import com.flowinter.application.application.RecruitmentWorkPriorityResponseItem;
import com.flowinter.application.application.RecruitmentWorkPriorityResponseService;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.integration.hermes.HermesClientException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecruitmentWorkPriorityController.class)
class RecruitmentWorkPriorityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RecruitmentWorkPriorityResponseService recruitmentWorkPriorityResponseService;

    @Test
    void returnsPrioritiesWithActualCandidateContext() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentWorkPriorityResponseService.analyzeToday()).thenReturn(
                new RecruitmentWorkPriorityResponse(List.of(
                        new RecruitmentWorkPriorityResponseItem(
                                applicationId,
                                "김지원",
                                "Backend Engineer",
                                ApplicationStage.INTERVIEW,
                                73,
                                3,
                                false,
                                "면접 단계에서 장시간 경과했고 여러 업무가 남아 있습니다.",
                                "면접관 배정과 남은 업무를 확인하세요."
                        )
                ))
        );

        mockMvc.perform(post("/api/recruitment-work-priorities/analyze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorities[0].applicationId").value(applicationId.toString()))
                .andExpect(jsonPath("$.priorities[0].candidateName").value("김지원"))
                .andExpect(jsonPath("$.priorities[0].jobTitle").value("Backend Engineer"))
                .andExpect(jsonPath("$.priorities[0].currentStage").value("INTERVIEW"))
                .andExpect(jsonPath("$.priorities[0].hoursInCurrentStage").value(73))
                .andExpect(jsonPath("$.priorities[0].pendingWorkItemCount").value(3))
                .andExpect(jsonPath("$.priorities[0].interviewerAssigned").value(false))
                .andExpect(jsonPath("$.priorities[0].reason")
                        .value("면접 단계에서 장시간 경과했고 여러 업무가 남아 있습니다."))
                .andExpect(jsonPath("$.priorities[0].recommendedAction")
                        .value("면접관 배정과 남은 업무를 확인하세요."));

        verify(recruitmentWorkPriorityResponseService).analyzeToday();
    }

    @Test
    void returnsOkWithAnEmptyPriorityList() throws Exception {
        when(recruitmentWorkPriorityResponseService.analyzeToday()).thenReturn(
                new RecruitmentWorkPriorityResponse(List.of())
        );

        mockMvc.perform(post("/api/recruitment-work-priorities/analyze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorities").isArray())
                .andExpect(jsonPath("$.priorities").isEmpty());
    }

    @Test
    void mapsPriorityAnalysisFailureToBadGateway() throws Exception {
        when(recruitmentWorkPriorityResponseService.analyzeToday())
                .thenThrow(new RecruitmentWorkPriorityAnalysisException("invalid AI response"));

        mockMvc.perform(post("/api/recruitment-work-priorities/analyze"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail")
                        .value("Recruitment work priority analysis is temporarily unavailable."));
    }

    @Test
    void mapsHermesFailureToBadGateway() throws Exception {
        when(recruitmentWorkPriorityResponseService.analyzeToday())
                .thenThrow(new HermesClientException("gateway failed"));

        mockMvc.perform(post("/api/recruitment-work-priorities/analyze"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail")
                        .value("Recruitment analysis is temporarily unavailable."));
    }
}
