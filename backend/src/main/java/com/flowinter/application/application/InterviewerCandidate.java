package com.flowinter.application.application;

import java.util.UUID;

public record InterviewerCandidate(
        UUID id,
        String name,
        String email,
        String roleTitle
) {
}
