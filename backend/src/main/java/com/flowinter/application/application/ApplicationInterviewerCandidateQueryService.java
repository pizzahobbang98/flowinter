package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.InterviewerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ApplicationInterviewerCandidateQueryService {

    private final ApplicationRepository applicationRepository;
    private final InterviewerAssignmentService interviewerAssignmentService;
    private final InterviewerProfileRepository interviewerProfileRepository;

    public ApplicationInterviewerCandidateQueryService(
            ApplicationRepository applicationRepository,
            InterviewerAssignmentService interviewerAssignmentService,
            InterviewerProfileRepository interviewerProfileRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.interviewerAssignmentService = interviewerAssignmentService;
        this.interviewerProfileRepository = interviewerProfileRepository;
    }

    @Transactional(readOnly = true)
    public ApplicationInterviewerCandidatesResponse findCandidates(UUID applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));
        InterviewerCandidateTeam team = new InterviewerCandidateTeam(
                application.getJob().getDepartmentName()
        );

        if (application.getCurrentStage() != ApplicationStage.INTERVIEW
                || interviewerAssignmentService.isAssigned(application)) {
            return new ApplicationInterviewerCandidatesResponse(team, List.of());
        }

        List<InterviewerCandidate> interviewers = interviewerProfileRepository
                .findByDepartmentNameAndInterviewerEligibleTrueOrderByNameAscIdAsc(team.name())
                .stream()
                .map(profile -> new InterviewerCandidate(
                        profile.getId(),
                        profile.getName(),
                        profile.getEmail(),
                        profile.getRoleTitle()
                ))
                .toList();

        return new ApplicationInterviewerCandidatesResponse(team, interviewers);
    }
}
