package com.flowinter.application.application;

import java.util.UUID;

public class ApplicationJobNotFoundException extends RuntimeException {

    public ApplicationJobNotFoundException(UUID jobId) {
        super("Job was not found: " + jobId);
    }
}
