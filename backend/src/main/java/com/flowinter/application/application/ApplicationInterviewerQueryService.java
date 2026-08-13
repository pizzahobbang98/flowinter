package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ApplicationInterviewerQueryService {

    private final ApplicationRepository applicationRepository;
    private final InterviewerAssignmentRepository interviewerAssignmentRepository;

    public ApplicationInterviewerQueryService(
            ApplicationRepository applicationRepository,
            InterviewerAssignmentRepository interviewerAssignmentRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.interviewerAssignmentRepository = interviewerAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public ApplicationInterviewersResponse findInterviewers(UUID applicationId) {
        applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return new ApplicationInterviewersResponse(
                applicationId,
                interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(applicationId)
                        .stream()
                        .map(assignment -> {
                            var profile = assignment.getInterviewerProfile();
                            return new ApplicationInterviewer(
                                    profile.getId(),
                                    profile.getName(),
                                    profile.getEmail(),
                                    profile.getDepartmentName(),
                                    profile.getRoleTitle()
                            );
                        })
                        .toList()
        );
    }
}
