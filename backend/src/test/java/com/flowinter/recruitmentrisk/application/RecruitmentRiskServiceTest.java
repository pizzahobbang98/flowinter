package com.flowinter.recruitmentrisk.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.integration.hermes.HermesClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecruitmentRiskServiceTest {

    private final HermesClient hermesClient = mock(HermesClient.class);
    private final RecruitmentRiskService recruitmentRiskService = new RecruitmentRiskService(
            hermesClient,
            new ObjectMapper()
    );

    @Test
    void analyzesRiskAndReturnsStructuredToolResult() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"riskLevel":"HIGH","issueType":"MULTIPLE_ISSUES","reason":"Stage delay and missing interviewer assignment.","recommendedAction":"Assign an interviewer."}
                """);

        RecruitmentRiskResult result = recruitmentRiskService.analyze(request());

        assertThat(result.riskLevel()).isEqualTo("HIGH");
        assertThat(result.issueType()).isEqualTo("MULTIPLE_ISSUES");
        assertThat(result.reason()).isEqualTo("Stage delay and missing interviewer assignment.");
        assertThat(result.recommendedAction()).isEqualTo("Assign an interviewer.");
    }

    @Test
    void sendsPluginToolInstructionAndExactInputValuesToHermes() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"riskLevel":"HIGH","issueType":"MULTIPLE_ISSUES"}
                """);

        recruitmentRiskService.analyze(request());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(hermesClient).chat(prompt.capture());

        assertThat(prompt.getValue())
                .contains("analyze_recruitment_risk")
                .contains("applicationStage: INTERVIEW")
                .contains("hoursInCurrentStage: 72")
                .contains("pendingWorkItemCount: 2")
                .contains("interviewerAssigned: false")
                .contains("Do not generate or recommend interview questions.")
                .contains("Do not create an interview guide.");
    }

    @Test
    void rejectsMalformedHermesResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("not-json");

        assertThatThrownBy(() -> recruitmentRiskService.analyze(request()))
                .isInstanceOf(RecruitmentRiskAnalysisException.class)
                .hasMessage("Hermes recruitment risk response was not valid JSON");
    }

    @Test
    void rejectsHermesResponseWithoutRequiredRiskFields() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"reason":"No risk fields"}
                """);

        assertThatThrownBy(() -> recruitmentRiskService.analyze(request()))
                .isInstanceOf(RecruitmentRiskAnalysisException.class)
                .hasMessage("Hermes recruitment risk response did not contain riskLevel and issueType");
    }

    private RecruitmentRiskRequest request() {
        return new RecruitmentRiskRequest("INTERVIEW", 72, 2, false);
    }
}
