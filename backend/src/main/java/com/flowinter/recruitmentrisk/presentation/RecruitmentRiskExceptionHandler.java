package com.flowinter.recruitmentrisk.presentation;

import com.flowinter.integration.hermes.HermesClientException;
import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.RecruitmentWorkPriorityAnalysisException;
import com.flowinter.application.presentation.RecruitmentWorkPriorityController;
import com.flowinter.recruitmentrisk.application.RecruitmentRiskAnalysisException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {
        RecruitmentRiskController.class,
        ApplicationRecruitmentRiskController.class,
        RecruitmentWorkPriorityController.class
})
public class RecruitmentRiskExceptionHandler {

    @ExceptionHandler(RecruitmentRiskAnalysisException.class)
    ProblemDetail handleRecruitmentRiskGatewayFailure(RecruitmentRiskAnalysisException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Recruitment risk analysis is temporarily unavailable."
        );
    }

    @ExceptionHandler(RecruitmentWorkPriorityAnalysisException.class)
    ProblemDetail handleRecruitmentWorkPriorityGatewayFailure(
            RecruitmentWorkPriorityAnalysisException exception
    ) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Recruitment work priority analysis is temporarily unavailable."
        );
    }

    @ExceptionHandler(HermesClientException.class)
    ProblemDetail handleHermesGatewayFailure(HermesClientException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Recruitment analysis is temporarily unavailable."
        );
    }

    @ExceptionHandler(ApplicationNotFoundException.class)
    ProblemDetail handleApplicationNotFound(ApplicationNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "Application was not found."
        );
    }
}
