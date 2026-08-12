package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskAnalysisException;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskResult;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationRecruitmentRiskController.class)
class ApplicationRecruitmentRiskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RecruitmentRiskService recruitmentRiskService;

    @Test
    void analyzesRiskForApplicationIdAndReturnsExistingResponseFormat() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskService.analyze(applicationId)).thenReturn(
                new RecruitmentRiskResult(
                        "HIGH",
                        "MULTIPLE_ISSUES",
                        "The application has multiple operational risks.",
                        "Assign an interviewer."
                )
        );

        mockMvc.perform(post("/api/applications/{applicationId}/recruitment-risks/analyze", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.issueType").value("MULTIPLE_ISSUES"))
                .andExpect(jsonPath("$.reason").value("The application has multiple operational risks."))
                .andExpect(jsonPath("$.recommendedAction").value("Assign an interviewer."));

        ArgumentCaptor<UUID> applicationIdCaptor = ArgumentCaptor.forClass(UUID.class);
        verify(recruitmentRiskService).analyze(applicationIdCaptor.capture());
        assertThat(applicationIdCaptor.getValue()).isEqualTo(applicationId);
    }

    @Test
    void mapsMissingApplicationToNotFound() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskService.analyze(applicationId))
                .thenThrow(new ApplicationNotFoundException(applicationId));

        mockMvc.perform(post("/api/applications/{applicationId}/recruitment-risks/analyze", applicationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Application was not found."));
    }

    @Test
    void keepsGatewayFailureMappingForApplicationAnalysis() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskService.analyze(applicationId))
                .thenThrow(new RecruitmentRiskAnalysisException("invalid agent response"));

        mockMvc.perform(post("/api/applications/{applicationId}/recruitment-risks/analyze", applicationId))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail")
                        .value("Recruitment risk analysis is temporarily unavailable."));
    }
}
