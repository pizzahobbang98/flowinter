package com.flowinter.demo;

import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import com.flowinter.application.application.ApplicationService;
import com.flowinter.application.application.HRWorkItemService;
import com.flowinter.application.application.InterviewerAssignmentService;
import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
import com.flowinter.application.domain.HRWorkItemRepository;
import com.flowinter.application.domain.InterviewerProfileRepository;
import com.flowinter.application.domain.InterviewerAssignmentRepository;
import com.flowinter.candidate.domain.Candidate;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.JobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles({"test", "demo"})
@TestPropertySource(properties = "spring.sql.init.mode=never")
@Import({
        DemoFixtureInitializer.class,
        ApplicationService.class,
        HRWorkItemService.class,
        InterviewerAssignmentService.class,
        ApplicationOperationQueryService.class,
        DemoFixtureInitializerTest.FixedClockConfiguration.class
})
class DemoFixtureInitializerTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-13T00:00:00Z");

    @Autowired
    private DemoFixtureInitializer demoFixtureInitializer;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private HRWorkItemRepository hrWorkItemRepository;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Autowired
    private InterviewerAssignmentRepository interviewerAssignmentRepository;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private HRWorkItemService hrWorkItemService;

    @Autowired
    private InterviewerAssignmentService interviewerAssignmentService;

    @Autowired
    private ApplicationOperationQueryService applicationOperationQueryService;

    @Test
    void createsIdempotentDemoApplicationsForTheOperationsQueue() throws Exception {
        demoFixtureInitializer.run(new DefaultApplicationArguments());

        Candidate kimJiwon = candidateRepository.findByEmail("demo.kim.jiwon@flowinter.test").orElseThrow();
        Application riskApplication = applicationRepository.findByCandidateIdAndJobId(
                kimJiwon.getId(),
                jobRepository.findByJobCode("DEMO-BE-001").orElseThrow().getId()
        ).orElseThrow();

        assertThat(riskApplication.getCurrentStage()).isEqualTo(ApplicationStage.INTERVIEW);
        assertThat(riskApplication.getApplicationCode()).isEqualTo("APP-2026-000001");
        assertThat(applicationService.calculateHoursInCurrentStage(riskApplication.getId())).isEqualTo(73);
        assertThat(hrWorkItemService.countPending(riskApplication.getId())).isEqualTo(3);
        assertThat(interviewerAssignmentService.isAssigned(riskApplication.getId())).isFalse();
        var activeApplications = applicationOperationQueryService.findActiveApplications();

        assertThat(candidateRepository.count()).isEqualTo(35);
        assertThat(jobRepository.count()).isEqualTo(10);
        assertThat(applicationRepository.count()).isEqualTo(35);
        assertThat(activeApplications).hasSize(31);
        assertThat(applicationRepository.findAll())
                .filteredOn(application -> application.getCurrentStage().isTerminal())
                .hasSize(4);
        assertThat(activeApplications)
                .filteredOn(summary -> summary.currentStage() == ApplicationStage.DOCUMENT_REVIEW)
                .hasSize(9);
        assertThat(activeApplications)
                .filteredOn(summary -> summary.currentStage() == ApplicationStage.INTERVIEW)
                .hasSize(14);
        assertThat(activeApplications)
                .filteredOn(summary -> summary.currentStage() == ApplicationStage.DECISION)
                .hasSize(8);
        assertThat(activeApplications)
                .filteredOn(summary -> summary.hoursInCurrentStage() >= 48)
                .hasSize(9);
        assertThat(activeApplications)
                .extracting(ApplicationOperationSummary::pendingWorkItemCount)
                .contains(0L, 1L)
                .anyMatch(count -> count >= 2);
        assertThat(hrWorkItemRepository.count()).isEqualTo(26);
        assertThat(interviewerProfileRepository.count()).isEqualTo(13);
        assertThat(interviewerProfileRepository.findByEmail("demo.backend.lead@flowinter.test")
                .orElseThrow().getGoogleCalendarId()).isNull();
        assertThat(interviewerProfileRepository.findByEmail("demo.backend.senior@flowinter.test")
                .orElseThrow().getGoogleCalendarId()).isNull();
        assertThat(interviewerProfileRepository.findByEmail("demo.ai.lead@flowinter.test")
                .orElseThrow().getGoogleCalendarId()).isNull();
        assertThat(interviewerProfileRepository.findByEmail("demo.ml.engineer@flowinter.test")
                .orElseThrow().getGoogleCalendarId()).isNull();
        assertThat(interviewerProfileRepository.findByEmail("demo.backend.engineer@flowinter.test")
                .orElseThrow().getGoogleCalendarId()).isNull();
        Application normalInterview = applicationRepository.findByCandidateIdAndJobId(
                candidateRepository.findByEmail("demo.park.minsu@flowinter.test").orElseThrow().getId(),
                jobRepository.findByJobCode("DEMO-BE-001").orElseThrow().getId()
        ).orElseThrow();
        Application aiCalendarInterview = applicationRepository.findByCandidateIdAndJobId(
                candidateRepository.findByEmail("demo.seojun@flowinter.test").orElseThrow().getId(),
                jobRepository.findByJobCode("DEMO-AI-001").orElseThrow().getId()
        ).orElseThrow();
        assertThat(normalInterview.getApplicationCode()).isEqualTo("APP-2026-000002");
        assertThat(aiCalendarInterview.getApplicationCode()).isEqualTo("APP-2026-000016");
        assertThat(applicationRepository.findByApplicationCode("APP-2026-000004"))
                .hasValueSatisfying(application -> assertThat(application.getCandidate().getName())
                        .isEqualTo("최유진"));
        assertThat(applicationRepository.findAll())
                .extracting(Application::getApplicationCode)
                .doesNotHaveDuplicates();
        assertThat(interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(
                normalInterview.getId()
        )).extracting(assignment -> assignment.getInterviewerProfile().getEmail())
                .containsExactlyInAnyOrder(
                        "demo.backend.lead@flowinter.test",
                        "demo.backend.senior@flowinter.test"
                );
        assertThat(interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(
                aiCalendarInterview.getId()
        )).extracting(assignment -> assignment.getInterviewerProfile().getEmail())
                .containsExactlyInAnyOrder(
                        "demo.ai.lead@flowinter.test",
                        "demo.ml.engineer@flowinter.test"
                );
        assertThat(activeApplications)
                .filteredOn(summary -> summary.currentStage() == ApplicationStage.INTERVIEW)
                .filteredOn(ApplicationOperationSummary::interviewerAssigned)
                .hasSize(9);
        assertThat(activeApplications)
                .filteredOn(summary -> summary.currentStage() == ApplicationStage.INTERVIEW)
                .filteredOn(summary -> !summary.interviewerAssigned())
                .hasSize(5);
        assertThat(activeApplications)
                .extracting(ApplicationOperationSummary::candidateName)
                .contains("김지원", "박민수", "이서연", "최유진")
                .doesNotContain("윤종료", "양소희", "성재민", "진가은");
        assertThat(applicationRepository.findAll())
                .filteredOn(application -> !application.getCurrentStage().isTerminal())
                .extracting(application -> application.getCandidate().getId())
                .doesNotHaveDuplicates();

        demoFixtureInitializer.run(new DefaultApplicationArguments());

        assertThat(candidateRepository.count()).isEqualTo(35);
        assertThat(jobRepository.count()).isEqualTo(10);
        assertThat(applicationRepository.count()).isEqualTo(35);
        assertThat(hrWorkItemRepository.count()).isEqualTo(26);
        assertThat(interviewerProfileRepository.count()).isEqualTo(13);
        assertThat(interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(
                normalInterview.getId()
        )).hasSize(2);
        assertThat(interviewerAssignmentRepository.findByApplicationIdOrderByCreatedAtAscIdAsc(
                aiCalendarInterview.getId()
        )).hasSize(2);
        assertThat(hrWorkItemService.countPending(riskApplication.getId())).isEqualTo(3);
        assertThat(applicationRepository.findByCandidateIdAndJobId(
                kimJiwon.getId(),
                jobRepository.findByJobCode("DEMO-BE-001").orElseThrow().getId()
        )).hasValueSatisfying(application -> assertThat(application.getApplicationCode())
                .isEqualTo("APP-2026-000001"));
    }

    @Test
    void refreshesExistingActiveDemoApplicationStageElapsedTimes() throws Exception {
        demoFixtureInitializer.run(new DefaultApplicationArguments());

        Application normalInterview = applicationRepository.findByCandidateIdAndJobId(
                candidateRepository.findByEmail("demo.park.minsu@flowinter.test").orElseThrow().getId(),
                jobRepository.findByJobCode("DEMO-BE-001").orElseThrow().getId()
        ).orElseThrow();
        normalInterview.changeStage(ApplicationStage.INTERVIEW, FIXED_NOW.minus(Duration.ofHours(240)));
        applicationRepository.saveAndFlush(normalInterview);

        demoFixtureInitializer.run(new DefaultApplicationArguments());

        assertThat(normalInterview.getApplicationCode()).isEqualTo("APP-2026-000002");
        assertThat(applicationService.calculateHoursInCurrentStage(normalInterview.getId())).isEqualTo(18);
        assertThat(applicationOperationQueryService.findActiveApplications())
                .filteredOn(summary -> summary.hoursInCurrentStage() >= 48)
                .hasSize(9);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
