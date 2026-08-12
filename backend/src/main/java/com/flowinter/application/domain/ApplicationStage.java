package com.flowinter.application.domain;

import java.util.EnumSet;
import java.util.Set;

public enum ApplicationStage {
    DOCUMENT_REVIEW,
    INTERVIEW,
    DECISION,
    HIRED,
    REJECTED;

    public boolean isTerminal() {
        return this == HIRED || this == REJECTED;
    }

    public static Set<ApplicationStage> activeStages() {
        return EnumSet.of(DOCUMENT_REVIEW, INTERVIEW, DECISION);
    }
}
