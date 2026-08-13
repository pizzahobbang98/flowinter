package com.flowinter.recruitmentrisk.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowinter.integration.hermes.HermesClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
public class RecruitmentRiskService {

    private final HermesClient hermesClient;
    private final ObjectMapper objectMapper;
    private final RecruitmentRiskContextService recruitmentRiskContextService;

    public RecruitmentRiskService(
            HermesClient hermesClient,
            ObjectMapper objectMapper,
            RecruitmentRiskContextService recruitmentRiskContextService
    ) {
        this.hermesClient = hermesClient;
        this.objectMapper = objectMapper;
        this.recruitmentRiskContextService = recruitmentRiskContextService;
    }

    public RecruitmentRiskResult analyze(UUID applicationId) {
        RecruitmentRiskContext context = recruitmentRiskContextService.build(applicationId);

        return analyze(new RecruitmentRiskRequest(
                context.applicationStage().name(),
                Math.toIntExact(context.hoursInCurrentStage()),
                Math.toIntExact(context.pendingWorkItemCount()),
                context.interviewerAssigned()
        ));
    }

    public RecruitmentRiskResult analyze(RecruitmentRiskRequest request) {
        validate(request);

        String response = hermesClient.chat(buildPrompt(request));
        return parseResult(response);
    }

    private void validate(RecruitmentRiskRequest request) {
        if (request == null
                || !StringUtils.hasText(request.applicationStage())
                || request.hoursInCurrentStage() == null
                || request.pendingWorkItemCount() == null
                || request.interviewerAssigned() == null) {
            throw new IllegalArgumentException(
                    "applicationStage, hoursInCurrentStage, pendingWorkItemCount, and interviewerAssigned are required"
            );
        }
    }

    private String buildPrompt(RecruitmentRiskRequest request) {
        return """
                This is a recruitment operations risk analysis.
                Use the project-local analyze_recruitment_risk tool with the supplied values exactly as provided.
                Do not generate or recommend interview questions. Do not create an interview guide.

                applicationStage: %s
                hoursInCurrentStage: %d
                pendingWorkItemCount: %d
                interviewerAssigned: %s

                After the tool returns, respond with JSON only, without a Markdown code fence. Use the tool result fields: riskLevel, issueType, reason, and recommendedAction.
                Keep riskLevel and issueType as the tool result values. Write reason and recommendedAction in Korean.
                """.formatted(
                request.applicationStage(),
                request.hoursInCurrentStage(),
                request.pendingWorkItemCount(),
                request.interviewerAssigned()
        );
    }

    private RecruitmentRiskResult parseResult(String response) {
        if (!StringUtils.hasText(response)) {
            throw new RecruitmentRiskAnalysisException("Hermes recruitment risk response was blank");
        }

        try {
            RecruitmentRiskResult result = objectMapper.readValue(response, RecruitmentRiskResult.class);

            if (!StringUtils.hasText(result.riskLevel()) || !StringUtils.hasText(result.issueType())) {
                throw new RecruitmentRiskAnalysisException(
                        "Hermes recruitment risk response did not contain riskLevel and issueType"
                );
            }

            return result;
        } catch (JsonProcessingException exception) {
            throw new RecruitmentRiskAnalysisException(
                    "Hermes recruitment risk response was not valid JSON", exception
            );
        }
    }
}
