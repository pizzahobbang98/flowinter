package com.flowinter.application.application;

import java.util.List;

public record ApplicationInterviewerCandidatesResponse(
        InterviewerCandidateTeam team,
        List<InterviewerCandidate> interviewers
) {

    public ApplicationInterviewerCandidatesResponse {
        interviewers = List.copyOf(interviewers);
    }
}
