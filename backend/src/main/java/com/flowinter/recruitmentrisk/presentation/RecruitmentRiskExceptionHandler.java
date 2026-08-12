package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.integration.hermes.HermesClientException;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskAnalysisException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = RecruitmentRiskController.class)
public class RecruitmentRiskExceptionHandler {

    @ExceptionHandler({RecruitmentRiskAnalysisException.class, HermesClientException.class})
    ProblemDetail handleGatewayFailure(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Recruitment risk analysis is temporarily unavailable."
        );
    }
}
