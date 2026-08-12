package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.integration.hermes.HermesClientException;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskAnalysisException;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskRequest;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskResult;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecruitmentRiskController.class)
class RecruitmentRiskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RecruitmentRiskService recruitmentRiskService;

    @Test
    void analyzesRecruitmentRisk() throws Exception {
        when(recruitmentRiskService.analyze(any(RecruitmentRiskRequest.class))).thenReturn(
                new RecruitmentRiskResult(
                        "HIGH",
                        "MULTIPLE_ISSUES",
                        "The application has multiple operational risks.",
                        "Assign an interviewer."
                )
        );

        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.issueType").value("MULTIPLE_ISSUES"))
                .andExpect(jsonPath("$.reason").value("The application has multiple operational risks."))
                .andExpect(jsonPath("$.recommendedAction").value("Assign an interviewer."));
    }

    @Test
    void acceptsResultWithoutOptionalReasonOrRecommendedAction() throws Exception {
        when(recruitmentRiskService.analyze(any(RecruitmentRiskRequest.class))).thenReturn(
                new RecruitmentRiskResult("HIGH", "MULTIPLE_ISSUES", null, null)
        );

        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.issueType").value("MULTIPLE_ISSUES"));
    }

    @Test
    void rejectsBlankApplicationStageWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationStage":" ","hoursInCurrentStage":72,"pendingWorkItemCount":3,"interviewerAssigned":false}
                                """))
                .andExpect(status().isBadRequest());

        verify(recruitmentRiskService, never()).analyze(any(RecruitmentRiskRequest.class));
    }

    @Test
    void rejectsNegativeHoursInCurrentStage() throws Exception {
        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationStage":"INTERVIEW","hoursInCurrentStage":-1,"pendingWorkItemCount":3,"interviewerAssigned":false}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNegativePendingWorkItemCount() throws Exception {
        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationStage":"INTERVIEW","hoursInCurrentStage":72,"pendingWorkItemCount":-1,"interviewerAssigned":false}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mapsRecruitmentRiskAnalysisFailureToBadGateway() throws Exception {
        when(recruitmentRiskService.analyze(any(RecruitmentRiskRequest.class)))
                .thenThrow(new RecruitmentRiskAnalysisException("invalid agent response"));

        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isBadGateway());
    }

    @Test
    void mapsHermesClientFailureToBadGateway() throws Exception {
        when(recruitmentRiskService.analyze(any(RecruitmentRiskRequest.class)))
                .thenThrow(new HermesClientException("gateway failed"));

        mockMvc.perform(post("/api/recruitment-risks/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isBadGateway());
    }

    private String validRequest() {
        return """
                {"applicationStage":"INTERVIEW","hoursInCurrentStage":72,"pendingWorkItemCount":3,"interviewerAssigned":false}
                """;
    }
}
