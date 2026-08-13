package com.flowinter.application.application;

import java.util.List;
import java.util.UUID;

public record ApplicationInterviewersResponse(
        UUID applicationId,
        List<ApplicationInterviewer> interviewers
) {
}
