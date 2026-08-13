package com.flowinter.application.presentation;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.ApplicationPendingWorkItemQueryService;
import com.flowinter.application.application.ApplicationPendingWorkItemsResponse;
import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import com.flowinter.application.application.PendingHRWorkItem;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.HRWorkItemStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationOperationController.class)
class ApplicationOperationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationOperationQueryService applicationOperationQueryService;

    @MockBean
    private ApplicationPendingWorkItemQueryService applicationPendingWorkItemQueryService;

    @Test
    void returnsActiveApplicationOperationSummaries() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(applicationOperationQueryService.findActiveApplications()).thenReturn(List.of(
                new ApplicationOperationSummary(
                        applicationId,
                        "김지원",
                        "j.support@example.test",
                        "Backend Engineer",
                        ApplicationStage.INTERVIEW,
                        73,
                        3,
                        false
                )
        ));

        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].applicationId").value(applicationId.toString()))
                .andExpect(jsonPath("$[0].candidateName").value("김지원"))
                .andExpect(jsonPath("$[0].candidateEmail").value("j.support@example.test"))
                .andExpect(jsonPath("$[0].jobTitle").value("Backend Engineer"))
                .andExpect(jsonPath("$[0].currentStage").value("INTERVIEW"))
                .andExpect(jsonPath("$[0].hoursInCurrentStage").value(73))
                .andExpect(jsonPath("$[0].pendingWorkItemCount").value(3))
                .andExpect(jsonPath("$[0].interviewerAssigned").value(false));

        verify(applicationOperationQueryService).findActiveApplications();
    }

    @Test
    void returnsOnlyPendingWorkItemsForAnApplication() throws Exception {
        UUID applicationId = UUID.randomUUID();
        UUID workItemId = UUID.randomUUID();
        when(applicationPendingWorkItemQueryService.findPendingWorkItems(applicationId)).thenReturn(
                new ApplicationPendingWorkItemsResponse(List.of(
                        new PendingHRWorkItem(
                                workItemId,
                                "interviewer assignment",
                                HRWorkItemStatus.PENDING
                        )
                ))
        );

        mockMvc.perform(get("/api/applications/{applicationId}/work-items", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workItems[0].id").value(workItemId.toString()))
                .andExpect(jsonPath("$.workItems[0].type").value("interviewer assignment"))
                .andExpect(jsonPath("$.workItems[0].status").value("PENDING"));

        verify(applicationPendingWorkItemQueryService).findPendingWorkItems(applicationId);
    }

    @Test
    void returnsNotFoundForAnUnknownApplicationWhenLoadingWorkItems() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(applicationPendingWorkItemQueryService.findPendingWorkItems(applicationId))
                .thenThrow(new ApplicationNotFoundException(applicationId));

        mockMvc.perform(get("/api/applications/{applicationId}/work-items", applicationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Application was not found."));
    }
}
