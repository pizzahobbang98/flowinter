package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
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
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return isAssigned(application);
    }

    public boolean isAssigned(Application application) {
        return interviewerAssignmentRepository.existsByApplicationId(application.getId());
    }
}
