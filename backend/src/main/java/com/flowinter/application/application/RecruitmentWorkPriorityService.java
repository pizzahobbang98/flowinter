package com.flowinter.application.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.integration.hermes.HermesClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class RecruitmentWorkPriorityService {

    private static final int MAX_PRIORITIES = 5;

    private final RecruitmentWorkPriorityCandidateService candidateService;
    private final HermesClient hermesClient;
    private final ObjectMapper objectMapper;

    public RecruitmentWorkPriorityService(
            RecruitmentWorkPriorityCandidateService candidateService,
            HermesClient hermesClient,
            ObjectMapper objectMapper
    ) {
        this.candidateService = candidateService;
        this.hermesClient = hermesClient;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public RecruitmentWorkPriorityResult analyzeToday() {
        return analyzeTodayWithCandidateContext().result();
    }

    @Transactional(readOnly = true)
    public RecruitmentWorkPriorityAnalysis analyzeTodayWithCandidateContext() {
        List<RecruitmentWorkPriorityCandidate> candidates = candidateService.findCandidates();
        if (candidates.isEmpty()) {
            return new RecruitmentWorkPriorityAnalysis(
                    candidates,
                    new RecruitmentWorkPriorityResult(List.of())
            );
        }

        String response = hermesClient.chat(buildPrompt(candidates));
        return new RecruitmentWorkPriorityAnalysis(candidates, parseResult(response, candidates));
    }

    private String buildPrompt(List<RecruitmentWorkPriorityCandidate> candidates) {
        String candidateContext = candidates.stream()
                .map(candidate -> """
                        applicationId: %s
                        candidateName: %s
                        jobTitle: %s
                        currentStage: %s
                        hoursInCurrentStage: %d
                        pendingWorkItemCount: %d
                        interviewerAssignmentStatus: %s
                        """.formatted(
                        candidate.applicationId(),
                        candidate.candidateName(),
                        candidate.jobTitle(),
                        candidate.currentStage(),
                        candidate.hoursInCurrentStage(),
                        candidate.pendingWorkItemCount(),
                        interviewerAssignmentStatus(candidate)
                ))
                .reduce((first, second) -> first + "\n" + second)
                .orElseThrow();

        return """
                You are an assistant that proposes the order in which HR recruitment operations should be checked today.
                You are not evaluating candidates. Do not assess candidate ability, score, rank, hiring likelihood, organizational fit, interview results, candidate intent, or make hire/reject recommendations.
                Use only facts in the candidate context. Do not infer circumstances that are not provided.
                Decide the order by considering together the number and combination of operational signals, hours in the current stage, pending HR work count, interviewer assignment needs for INTERVIEW applications, and whether the supplied facts directly indicate that checks may be needed to prevent recruitment progress from being delayed. Do not infer an actual blockage or delay beyond the supplied facts.
                In general, when no other supplied facts justify a different order, an application with multiple simultaneous operational signals should be considered before one with only a single operational signal. Do not sort only by hours in the current stage, and do not treat an application as more important solely because of its current stage.
                Do not use a fixed scoring system, formula, priority score, or risk score. This is an order for HR operational checks, not a ranking of candidates or their value, ability, or hiring likelihood.

                interviewerAssignmentStatus is applicable only when currentStage is INTERVIEW. NEEDS_ASSIGNMENT means an interviewer has not been assigned for an INTERVIEW application. ASSIGNED means an interviewer has been assigned for an INTERVIEW application. NOT_APPLICABLE means the application is not in INTERVIEW, so interviewer assignment is not an operational issue and must not be mentioned in reason or recommendedAction.

                In reason, explain why the application should be checked sooner using its actual operational signals rather than only listing values. Mention a stage delay only when hoursInCurrentStage is 48 or more. Mention pending HR work only when pendingWorkItemCount is greater than 0. Mention interviewer assignment only when interviewerAssignmentStatus is NEEDS_ASSIGNMENT.
                Apply the same factual limits to recommendedAction. Recommend only checks or follow-up based on supplied facts. Do not instruct HR to complete an interview, move an application to another stage, or make a final decision.

                Return JSON only, without a Markdown code fence, in this exact shape:
                {"priorities":[{"applicationId":"UUID","reason":"natural Korean explanation","recommendedAction":"natural Korean HR follow-up action"}]}

                Return at most 5 priorities. Each applicationId must be one of the supplied candidates and may appear only once.
                Write reason and recommendedAction in natural Korean for an HR operator. Do not expose internal code labels or developer terminology in those user-facing sentences.

                Candidate context:
                %s
                """.formatted(candidateContext);
    }

    private String interviewerAssignmentStatus(RecruitmentWorkPriorityCandidate candidate) {
        if (candidate.currentStage() != ApplicationStage.INTERVIEW) {
            return "NOT_APPLICABLE";
        }

        return candidate.interviewerAssigned() ? "ASSIGNED" : "NEEDS_ASSIGNMENT";
    }

    private RecruitmentWorkPriorityResult parseResult(
            String response,
            List<RecruitmentWorkPriorityCandidate> candidates
    ) {
        if (!StringUtils.hasText(response)) {
            throw new RecruitmentWorkPriorityAnalysisException(
                    "Hermes recruitment work priority response was blank"
            );
        }

        try {
            HermesPriorityResponse responsePayload = objectMapper.readValue(
                    response,
                    HermesPriorityResponse.class
            );
            if (responsePayload.priorities() == null) {
                throw new RecruitmentWorkPriorityAnalysisException(
                        "Hermes recruitment work priority response did not contain priorities"
                );
            }
            if (responsePayload.priorities().size() > MAX_PRIORITIES) {
                throw new RecruitmentWorkPriorityAnalysisException(
                        "Hermes recruitment work priority response contained more than 5 priorities"
                );
            }

            Set<UUID> candidateIds = candidates.stream()
                    .map(RecruitmentWorkPriorityCandidate::applicationId)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            Set<UUID> priorityIds = new HashSet<>();
            List<RecruitmentWorkPriority> priorities = new ArrayList<>();

            for (HermesPriority priority : responsePayload.priorities()) {
                if (priority == null || !StringUtils.hasText(priority.applicationId())) {
                    throw new RecruitmentWorkPriorityAnalysisException(
                            "Hermes recruitment work priority response contained a blank applicationId"
                    );
                }

                UUID applicationId = parseApplicationId(priority.applicationId());
                if (!candidateIds.contains(applicationId)) {
                    throw new RecruitmentWorkPriorityAnalysisException(
                            "Hermes recruitment work priority response contained an applicationId that was not in the candidates"
                    );
                }
                if (!priorityIds.add(applicationId)) {
                    throw new RecruitmentWorkPriorityAnalysisException(
                            "Hermes recruitment work priority response contained a duplicate applicationId"
                    );
                }
                if (!StringUtils.hasText(priority.reason())) {
                    throw new RecruitmentWorkPriorityAnalysisException(
                            "Hermes recruitment work priority response contained a blank reason"
                    );
                }
                if (!StringUtils.hasText(priority.recommendedAction())) {
                    throw new RecruitmentWorkPriorityAnalysisException(
                            "Hermes recruitment work priority response contained a blank recommendedAction"
                    );
                }

                priorities.add(new RecruitmentWorkPriority(
                        applicationId,
                        priority.reason(),
                        priority.recommendedAction()
                ));
            }

            return new RecruitmentWorkPriorityResult(List.copyOf(priorities));
        } catch (JsonProcessingException exception) {
            throw new RecruitmentWorkPriorityAnalysisException(
                    "Hermes recruitment work priority response was not valid JSON", exception
            );
        }
    }

    private UUID parseApplicationId(String applicationId) {
        try {
            return UUID.fromString(applicationId);
        } catch (IllegalArgumentException exception) {
            throw new RecruitmentWorkPriorityAnalysisException(
                    "Hermes recruitment work priority response contained an invalid applicationId",
                    exception
            );
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record HermesPriorityResponse(List<HermesPriority> priorities) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record HermesPriority(
            String applicationId,
            String reason,
            String recommendedAction
    ) {
    }
}
