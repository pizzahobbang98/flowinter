package com.flowinter.application.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.integration.hermes.HermesClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecruitmentWorkPriorityServiceTest {

    private static final UUID FIRST_APPLICATION_ID = UUID.fromString(
            "11111111-1111-1111-1111-111111111111"
    );
    private static final UUID SECOND_APPLICATION_ID = UUID.fromString(
            "22222222-2222-2222-2222-222222222222"
    );

    private final RecruitmentWorkPriorityCandidateService candidateService = mock(
            RecruitmentWorkPriorityCandidateService.class
    );
    private final HermesClient hermesClient = mock(HermesClient.class);
    private final RecruitmentWorkPriorityService recruitmentWorkPriorityService =
            new RecruitmentWorkPriorityService(candidateService, hermesClient, new ObjectMapper());

    @Test
    void analyzesMultipleCandidatesInOneHermesCallAndParsesPriorities() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[
                  {"applicationId":"11111111-1111-1111-1111-111111111111","reason":"면접 단계에서 73시간이 경과했고 미처리 HR 업무가 3건 있습니다.","recommendedAction":"면접관 배정과 남은 업무를 먼저 확인하세요."},
                  {"applicationId":"22222222-2222-2222-2222-222222222222","reason":"최종 결정 단계에 미처리 HR 업무가 1건 남아 있습니다.","recommendedAction":"남은 승인 업무를 확인하세요."}
                ]}
                """);

        RecruitmentWorkPriorityResult result = recruitmentWorkPriorityService.analyzeToday();

        assertThat(result.priorities())
                .extracting(RecruitmentWorkPriority::applicationId)
                .containsExactly(FIRST_APPLICATION_ID, SECOND_APPLICATION_ID);
        assertThat(result.priorities().getFirst().reason())
                .isEqualTo("면접 단계에서 73시간이 경과했고 미처리 HR 업무가 3건 있습니다.");
        verify(hermesClient, times(1)).chat(org.mockito.ArgumentMatchers.anyString());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(hermesClient).chat(prompt.capture());
        assertThat(prompt.getValue())
                .contains(
                        "applicationId: " + FIRST_APPLICATION_ID,
                        "candidateName: 김지원",
                        "jobTitle: Backend Engineer",
                        "currentStage: INTERVIEW",
                        "hoursInCurrentStage: 73",
                        "pendingWorkItemCount: 3",
                        "interviewerAssignmentStatus: NEEDS_ASSIGNMENT",
                        "applicationId: " + SECOND_APPLICATION_ID,
                        "candidateName: 이서연",
                        "jobTitle: Product Manager",
                        "currentStage: DECISION",
                        "hoursInCurrentStage: 12",
                        "pendingWorkItemCount: 1",
                        "interviewerAssignmentStatus: NOT_APPLICABLE",
                        "You are not evaluating candidates.",
                        "Use only facts in the candidate context.",
                        "number and combination of operational signals",
                        "multiple simultaneous operational signals should be considered before one with only a single operational signal",
                        "Do not sort only by hours in the current stage",
                        "Do not use a fixed scoring system, formula, priority score, or risk score.",
                        "not a ranking of candidates or their value, ability, or hiring likelihood.",
                        "explain why the application should be checked sooner using its actual operational signals",
                        "Write reason and recommendedAction in natural Korean",
                        "must not be mentioned in reason or recommendedAction",
                        "Do not instruct HR to complete an interview, move an application to another stage, or make a final decision."
                );
    }

    @Test
    void returnsEmptyPrioritiesWithoutCallingHermesWhenThereAreNoCandidates() {
        when(candidateService.findCandidates()).thenReturn(List.of());

        RecruitmentWorkPriorityResult result = recruitmentWorkPriorityService.analyzeToday();

        assertThat(result.priorities()).isEmpty();
        verify(hermesClient, never()).chat(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void callsHermesOnceEvenWhenThereAreFifteenCandidates() {
        List<RecruitmentWorkPriorityCandidate> fifteenCandidates = IntStream.rangeClosed(1, 15)
                .mapToObj(index -> candidate(
                        "00000000-0000-0000-0000-%012d".formatted(index),
                        "지원자" + index
                ))
                .toList();
        UUID firstApplicationId = fifteenCandidates.getFirst().applicationId();
        when(candidateService.findCandidates()).thenReturn(fifteenCandidates);
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":"%s","reason":"확인이 필요합니다.","recommendedAction":"확인하세요."}]}
                """.formatted(firstApplicationId));

        RecruitmentWorkPriorityResult result = recruitmentWorkPriorityService.analyzeToday();

        assertThat(result.priorities())
                .extracting(RecruitmentWorkPriority::applicationId)
                .containsExactly(firstApplicationId);
        verify(hermesClient, times(1)).chat(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void marksInterviewerAssignmentAsNotApplicableForDocumentReviewAndDecision() {
        RecruitmentWorkPriorityCandidate documentReview = new RecruitmentWorkPriorityCandidate(
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                "서류검토",
                "Data Engineer",
                ApplicationStage.DOCUMENT_REVIEW,
                12,
                1,
                false
        );
        RecruitmentWorkPriorityCandidate decision = new RecruitmentWorkPriorityCandidate(
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                "최종결정",
                "Product Manager",
                ApplicationStage.DECISION,
                12,
                1,
                false
        );
        RecruitmentWorkPriorityCandidate interview = new RecruitmentWorkPriorityCandidate(
                UUID.fromString("55555555-5555-5555-5555-555555555555"),
                "면접진행",
                "Backend Engineer",
                ApplicationStage.INTERVIEW,
                12,
                1,
                false
        );
        when(candidateService.findCandidates()).thenReturn(List.of(documentReview, decision, interview));
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":"33333333-3333-3333-3333-333333333333","reason":"미처리 HR 업무가 1건 있습니다.","recommendedAction":"남아 있는 HR 업무를 확인하세요."}]}
                """);

        recruitmentWorkPriorityService.analyzeToday();

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(hermesClient).chat(prompt.capture());
        assertThat(prompt.getValue())
                .contains(
                        "applicationId: 33333333-3333-3333-3333-333333333333",
                        "applicationId: 44444444-4444-4444-4444-444444444444",
                        "applicationId: 55555555-5555-5555-5555-555555555555"
                );
        assertThat(prompt.getValue())
                .contains("""
                        applicationId: 33333333-3333-3333-3333-333333333333
                        candidateName: 서류검토
                        jobTitle: Data Engineer
                        currentStage: DOCUMENT_REVIEW
                        hoursInCurrentStage: 12
                        pendingWorkItemCount: 1
                        interviewerAssignmentStatus: NOT_APPLICABLE
                        """)
                .contains("""
                        applicationId: 44444444-4444-4444-4444-444444444444
                        candidateName: 최종결정
                        jobTitle: Product Manager
                        currentStage: DECISION
                        hoursInCurrentStage: 12
                        pendingWorkItemCount: 1
                        interviewerAssignmentStatus: NOT_APPLICABLE
                        """)
                .contains("""
                        applicationId: 55555555-5555-5555-5555-555555555555
                        candidateName: 면접진행
                        jobTitle: Backend Engineer
                        currentStage: INTERVIEW
                        hoursInCurrentStage: 12
                        pendingWorkItemCount: 1
                        interviewerAssignmentStatus: NEEDS_ASSIGNMENT
                        """)
                .doesNotContain("interviewerAssigned:");
    }

    @Test
    void rejectsPriorityForAnApplicationThatWasNotACandidate() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":"33333333-3333-3333-3333-333333333333","reason":"확인이 필요합니다.","recommendedAction":"확인하세요."}]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained an applicationId that was not in the candidates");
    }

    @Test
    void rejectsDuplicateApplicationIds() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[
                  {"applicationId":"11111111-1111-1111-1111-111111111111","reason":"확인이 필요합니다.","recommendedAction":"확인하세요."},
                  {"applicationId":"11111111-1111-1111-1111-111111111111","reason":"다시 확인이 필요합니다.","recommendedAction":"다시 확인하세요."}
                ]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained a duplicate applicationId");
    }

    @Test
    void rejectsMalformedJson() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("not-json");

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response was not valid JSON");
    }

    @Test
    void rejectsResponseWithoutPriorities() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("{}");

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response did not contain priorities");
    }

    @Test
    void rejectsBlankApplicationId() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":" ","reason":"확인이 필요합니다.","recommendedAction":"확인하세요."}]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained a blank applicationId");
    }

    @Test
    void rejectsBlankReason() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":"11111111-1111-1111-1111-111111111111","reason":" ","recommendedAction":"확인하세요."}]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained a blank reason");
    }

    @Test
    void rejectsBlankRecommendedAction() {
        when(candidateService.findCandidates()).thenReturn(candidates());
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[{"applicationId":"11111111-1111-1111-1111-111111111111","reason":"확인이 필요합니다.","recommendedAction":" "}]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained a blank recommendedAction");
    }

    @Test
    void rejectsMoreThanFivePrioritiesInsteadOfSilentlyTruncatingThem() {
        List<RecruitmentWorkPriorityCandidate> sixCandidates = List.of(
                candidate("11111111-1111-1111-1111-111111111111", "지원자1"),
                candidate("22222222-2222-2222-2222-222222222222", "지원자2"),
                candidate("33333333-3333-3333-3333-333333333333", "지원자3"),
                candidate("44444444-4444-4444-4444-444444444444", "지원자4"),
                candidate("55555555-5555-5555-5555-555555555555", "지원자5"),
                candidate("66666666-6666-6666-6666-666666666666", "지원자6")
        );
        when(candidateService.findCandidates()).thenReturn(sixCandidates);
        when(hermesClient.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("""
                {"priorities":[
                  {"applicationId":"11111111-1111-1111-1111-111111111111","reason":"1","recommendedAction":"1"},
                  {"applicationId":"22222222-2222-2222-2222-222222222222","reason":"2","recommendedAction":"2"},
                  {"applicationId":"33333333-3333-3333-3333-333333333333","reason":"3","recommendedAction":"3"},
                  {"applicationId":"44444444-4444-4444-4444-444444444444","reason":"4","recommendedAction":"4"},
                  {"applicationId":"55555555-5555-5555-5555-555555555555","reason":"5","recommendedAction":"5"},
                  {"applicationId":"66666666-6666-6666-6666-666666666666","reason":"6","recommendedAction":"6"}
                ]}
                """);

        assertThatThrownBy(() -> recruitmentWorkPriorityService.analyzeToday())
                .isInstanceOf(RecruitmentWorkPriorityAnalysisException.class)
                .hasMessage("Hermes recruitment work priority response contained more than 5 priorities");
    }

    private List<RecruitmentWorkPriorityCandidate> candidates() {
        return List.of(
                new RecruitmentWorkPriorityCandidate(
                        FIRST_APPLICATION_ID,
                        "김지원",
                        "Backend Engineer",
                        ApplicationStage.INTERVIEW,
                        73,
                        3,
                        false
                ),
                new RecruitmentWorkPriorityCandidate(
                        SECOND_APPLICATION_ID,
                        "이서연",
                        "Product Manager",
                        ApplicationStage.DECISION,
                        12,
                        1,
                        true
                )
        );
    }

    private RecruitmentWorkPriorityCandidate candidate(String applicationId, String candidateName) {
        return new RecruitmentWorkPriorityCandidate(
                UUID.fromString(applicationId),
                candidateName,
                "Backend Engineer",
                ApplicationStage.INTERVIEW,
                48,
                1,
                false
        );
    }
}
