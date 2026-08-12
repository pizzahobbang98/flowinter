package com.flowinter.application.application;

import java.util.UUID;

public class ActiveApplicationAlreadyExistsException extends RuntimeException {

    public ActiveApplicationAlreadyExistsException(UUID candidateId) {
        super("Candidate already has an active application: " + candidateId);
    }
}
