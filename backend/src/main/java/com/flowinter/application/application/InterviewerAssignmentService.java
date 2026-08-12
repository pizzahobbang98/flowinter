package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InterviewerAssignmentService {

    private final ApplicationRepository applicationRepository;
    private final InterviewerAssignmentRepository interviewerAssignmentRepository;

    public InterviewerAssignmentService(
            ApplicationRepository applicationRepository,
            InterviewerAssignmentRepository interviewerAssignmentRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.interviewerAssignmentRepository = interviewerAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public boolean isAssigned(UUID applicationId) {
        applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return interviewerAssignmentRepository.existsByApplicationId(applicationId);
    }
}
