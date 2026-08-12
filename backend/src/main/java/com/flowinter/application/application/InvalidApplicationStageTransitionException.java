package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationStage;

public class InvalidApplicationStageTransitionException extends RuntimeException {

    public InvalidApplicationStageTransitionException(
            ApplicationStage currentStage,
            ApplicationStage targetStage
    ) {
        super("Invalid application stage transition: " + currentStage + " -> " + targetStage);
    }
}
