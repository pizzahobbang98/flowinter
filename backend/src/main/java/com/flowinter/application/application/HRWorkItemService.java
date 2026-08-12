package com.flowinter.application.application;

import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.HRWorkItemStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class HRWorkItemService {

    private final ApplicationRepository applicationRepository;
    private final HRWorkItemRepository hrWorkItemRepository;

    public HRWorkItemService(
            ApplicationRepository applicationRepository,
            HRWorkItemRepository hrWorkItemRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.hrWorkItemRepository = hrWorkItemRepository;
    }

    @Transactional(readOnly = true)
    public long countPending(UUID applicationId) {
        applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return hrWorkItemRepository.countByApplicationIdAndStatus(
                applicationId,
                HRWorkItemStatus.PENDING
        );
    }
}
