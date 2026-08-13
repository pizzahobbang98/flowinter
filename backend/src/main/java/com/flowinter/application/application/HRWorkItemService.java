package com.flowinter.application.application;

import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.HRWorkItem;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.HRWorkItemStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return countPending(application);
    }

    public long countPending(Application application) {
        return hrWorkItemRepository.countByApplicationIdAndStatus(
                application.getId(),
                HRWorkItemStatus.PENDING
        );
    }

    @Transactional(readOnly = true)
    public List<HRWorkItem> findPending(UUID applicationId) {
        applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(applicationId));

        return hrWorkItemRepository.findByApplicationIdAndStatusOrderByCreatedAtAscIdAsc(
                applicationId,
                HRWorkItemStatus.PENDING
        );
    }
}
