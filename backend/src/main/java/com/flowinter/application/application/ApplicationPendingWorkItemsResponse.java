package com.flowinter.application.application;

import java.util.List;

public record ApplicationPendingWorkItemsResponse(
        List<PendingHRWorkItem> workItems
) {

    public ApplicationPendingWorkItemsResponse {
        workItems = List.copyOf(workItems);
    }
}
