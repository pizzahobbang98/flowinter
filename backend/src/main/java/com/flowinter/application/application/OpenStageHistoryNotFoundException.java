package com.flowinter.application.application;

import java.util.UUID;

public class OpenStageHistoryNotFoundException extends RuntimeException {

    public OpenStageHistoryNotFoundException(UUID applicationId) {
        super("Open stage history was not found for application: " + applicationId);
    }
}
