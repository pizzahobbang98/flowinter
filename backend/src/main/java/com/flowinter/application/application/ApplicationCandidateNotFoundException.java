package com.flowinter.application.application;

import java.util.UUID;

public class ApplicationCandidateNotFoundException extends RuntimeException {

    public ApplicationCandidateNotFoundException(UUID candidateId) {
        super("Candidate was not found: " + candidateId);
    }
}
