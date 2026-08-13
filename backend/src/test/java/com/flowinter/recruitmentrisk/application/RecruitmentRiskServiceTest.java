package com.flowinter.recruitmentrisk.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.integration.hermes.HermesClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecruitmentRiskServiceTest {

    private final HermesClient hermesClient = mock(HermesClient.class);
    private final RecruitmentRiskContextService recruitmentRiskContextService = mock(
            RecruitmentRiskContextService.class
    );
    private final RecruitmentRiskService recruitmentRiskService = new RecruitmentRiskService(
            hermesClient,
            new ObjectMapper(),
            recruitmentRiskContextService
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
                .contains("Do not create an interview guide.")
                .contains("Keep riskLevel and issueType as the tool result values exactly as returned by the tool.")
                .contains("Write reason and recommendedAction in natural Korean for an HR operator.")
                .contains("Include the supplied numeric values when they are relevant.")
                .contains("Do not expose internal labels such as STAGE_DELAY, PENDING_WORK, INTERVIEWER_NOT_ASSIGNED, MULTIPLE_ISSUES, or HIGH")
                .contains("Do not infer or claim facts that are not in the supplied values")
                .contains("Do not recommend hiring, rejecting, cancelling an interview, or stopping recruitment.");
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

    @Test
    void analyzesApplicationContextThroughExistingHermesInputPath() {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskContextService.build(applicationId)).thenReturn(
                new RecruitmentRiskContext(ApplicationStage.INTERVIEW, 72, 3, false)
        );
        stubRiskResponse();

        recruitmentRiskService.analyze(applicationId);

        assertPromptContains(
                "applicationStage: INTERVIEW",
                "hoursInCurrentStage: 72",
                "pendingWorkItemCount: 3",
                "interviewerAssigned: false"
        );
    }

    @Test
    void passesAssignedInterviewerFromContextToHermes() {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskContextService.build(applicationId)).thenReturn(
                new RecruitmentRiskContext(ApplicationStage.INTERVIEW, 0, 0, true)
        );
        stubRiskResponse();

        recruitmentRiskService.analyze(applicationId);

        assertPromptContains("interviewerAssigned: true");
    }

    @Test
    void passesZeroPendingWorkItemsFromContextToHermes() {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskContextService.build(applicationId)).thenReturn(
                new RecruitmentRiskContext(ApplicationStage.INTERVIEW, 1, 0, false)
        );
        stubRiskResponse();

        recruitmentRiskService.analyze(applicationId);

        assertPromptContains("pendingWorkItemCount: 0");
    }

    @Test
    void preservesNonInterviewStageFromContext() {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskContextService.build(applicationId)).thenReturn(
                new RecruitmentRiskContext(ApplicationStage.DOCUMENT_REVIEW, 1, 0, false)
        );
        stubRiskResponse();

        recruitmentRiskService.analyze(applicationId);

        assertPromptContains("applicationStage: DOCUMENT_REVIEW");
    }

    @Test
    void propagatesMissingApplicationFromContextServiceWithoutCallingHermes() {
        UUID applicationId = UUID.randomUUID();
        when(recruitmentRiskContextService.build(applicationId))
                .thenThrow(new ApplicationNotFoundException(applicationId));

        assertThatThrownBy(() -> recruitmentRiskService.analyze(applicationId))
                .isInstanceOf(ApplicationNotFoundException.class);

        verify(hermesClient, never()).chat(org.mockito.ArgumentMatchers.anyString());
    }

    private RecruitmentRiskRequest request() {
        return new RecruitmentRiskRequest("INTERVIEW", 72, 2, false);
    }

    private void stubRiskResponse() {
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"riskLevel":"HIGH","issueType":"MULTIPLE_ISSUES"}
                """);
    }

    private void assertPromptContains(String... values) {
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(hermesClient).chat(prompt.capture());
        assertThat(prompt.getValue()).contains(values);
    }
}
