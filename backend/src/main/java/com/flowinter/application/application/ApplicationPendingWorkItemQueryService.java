package com.flowinter.application.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ApplicationPendingWorkItemQueryService {

    private final HRWorkItemService hrWorkItemService;

    public ApplicationPendingWorkItemQueryService(HRWorkItemService hrWorkItemService) {
        this.hrWorkItemService = hrWorkItemService;
    }

    @Transactional(readOnly = true)
    public ApplicationPendingWorkItemsResponse findPendingWorkItems(UUID applicationId) {
        return new ApplicationPendingWorkItemsResponse(
                hrWorkItemService.findPending(applicationId).stream()
                        .map(workItem -> new PendingHRWorkItem(
                                workItem.getId(),
                                workItem.getType(),
                                workItem.getStatus()
                        ))
                        .toList()
        );
    }
}
