package com.flowinter.application.application;

import java.util.UUID;

public class ApplicationNotFoundException extends RuntimeException {

    public ApplicationNotFoundException(UUID applicationId) {
        super("Application was not found: " + applicationId);
    }

    public ApplicationNotFoundException(String applicationCode) {
        super("Application was not found: " + applicationCode);
    }
}
