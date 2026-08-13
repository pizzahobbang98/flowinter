package com.flowinter.application.presentation;

import com.flowinter.application.application.ApplicationNotFoundException;
import com.flowinter.application.application.ApplicationInterviewerCandidateQueryService;
import com.flowinter.application.application.ApplicationInterviewerCandidatesResponse;
import com.flowinter.application.application.ApplicationInterviewer;
import com.flowinter.application.application.ApplicationInterviewerQueryService;
import com.flowinter.application.application.ApplicationInterviewersResponse;
import com.flowinter.application.application.ApplicationPendingWorkItemQueryService;
import com.flowinter.application.application.ApplicationPendingWorkItemsResponse;
import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import com.flowinter.application.application.PendingHRWorkItem;
import com.flowinter.application.application.InterviewerCandidate;
import com.flowinter.application.application.InterviewerCandidateTeam;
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

    @MockBean
    private ApplicationInterviewerCandidateQueryService applicationInterviewerCandidateQueryService;

    @MockBean
    private ApplicationInterviewerQueryService applicationInterviewerQueryService;

    @Test
    void returnsActiveApplicationOperationSummaries() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(applicationOperationQueryService.findActiveApplications()).thenReturn(List.of(
                new ApplicationOperationSummary(
                        applicationId,
                        "APP-2026-000001",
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
                .andExpect(jsonPath("$[0].applicationCode").value("APP-2026-000001"))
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
    void returnsApplicationByApplicationCode() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(applicationOperationQueryService.findApplicationByCode("APP-2026-000002")).thenReturn(
                new ApplicationOperationSummary(
                        applicationId,
                        "APP-2026-000002",
                        "박민수",
                        "demo.park.minsu@flowinter.test",
                        "Backend Engineer",
                        ApplicationStage.INTERVIEW,
                        18,
                        0,
                        true
                )
        );

        mockMvc.perform(get("/api/applications/by-code/{applicationCode}", "APP-2026-000002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(applicationId.toString()))
                .andExpect(jsonPath("$.applicationCode").value("APP-2026-000002"))
                .andExpect(jsonPath("$.candidateName").value("박민수"))
                .andExpect(jsonPath("$.candidateEmail").value("demo.park.minsu@flowinter.test"))
                .andExpect(jsonPath("$.jobTitle").value("Backend Engineer"))
                .andExpect(jsonPath("$.currentStage").value("INTERVIEW"));
    }

    @Test
    void returnsNotFoundForAnUnknownApplicationCode() throws Exception {
        when(applicationOperationQueryService.findApplicationByCode("APP-2026-999999"))
                .thenThrow(new ApplicationNotFoundException("APP-2026-999999"));

        mockMvc.perform(get("/api/applications/by-code/{applicationCode}", "APP-2026-999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Application was not found."));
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

    @Test
    void returnsInterviewerCandidatesForAnApplication() throws Exception {
        UUID applicationId = UUID.randomUUID();
        UUID interviewerId = UUID.randomUUID();
        when(applicationInterviewerCandidateQueryService.findCandidates(applicationId)).thenReturn(
                new ApplicationInterviewerCandidatesResponse(
                        new InterviewerCandidateTeam("Platform"),
                        List.of(new InterviewerCandidate(
                                interviewerId,
                                "김도현",
                                "demo.backend.lead@flowinter.test",
                                "Backend Lead"
                        ))
                )
        );

        mockMvc.perform(get("/api/applications/{applicationId}/interviewer-candidates", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.team.name").value("Platform"))
                .andExpect(jsonPath("$.interviewers[0].id").value(interviewerId.toString()))
                .andExpect(jsonPath("$.interviewers[0].name").value("김도현"))
                .andExpect(jsonPath("$.interviewers[0].email").value("demo.backend.lead@flowinter.test"))
                .andExpect(jsonPath("$.interviewers[0].roleTitle").value("Backend Lead"));

        verify(applicationInterviewerCandidateQueryService).findCandidates(applicationId);
    }

    @Test
    void returnsConfirmedInterviewersForAnApplication() throws Exception {
        UUID applicationId = UUID.randomUUID();
        UUID interviewerId = UUID.randomUUID();
        when(applicationInterviewerQueryService.findInterviewers(applicationId)).thenReturn(
                new ApplicationInterviewersResponse(applicationId, List.of(new ApplicationInterviewer(
                        interviewerId,
                        "김도현",
                        "demo.backend.lead@flowinter.test",
                        "Platform",
                        "Backend Lead"
                )))
        );

        mockMvc.perform(get("/api/applications/{applicationId}/interviewers", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(applicationId.toString()))
                .andExpect(jsonPath("$.interviewers[0].id").value(interviewerId.toString()))
                .andExpect(jsonPath("$.interviewers[0].name").value("김도현"))
                .andExpect(jsonPath("$.interviewers[0].email").value("demo.backend.lead@flowinter.test"))
                .andExpect(jsonPath("$.interviewers[0].departmentName").value("Platform"))
                .andExpect(jsonPath("$.interviewers[0].roleTitle").value("Backend Lead"));

        verify(applicationInterviewerQueryService).findInterviewers(applicationId);
    }

    @Test
    void returnsNotFoundForAnUnknownApplicationWhenLoadingConfirmedInterviewers() throws Exception {
        UUID applicationId = UUID.randomUUID();
        when(applicationInterviewerQueryService.findInterviewers(applicationId))
                .thenThrow(new ApplicationNotFoundException(applicationId));

        mockMvc.perform(get("/api/applications/{applicationId}/interviewers", applicationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Application was not found."));
    }
}
