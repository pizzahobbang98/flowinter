package com.flowinter.demo;

import com.flowinter.application.application.ApplicationOperationQueryService;
import com.flowinter.application.application.ApplicationOperationSummary;
import com.flowinter.application.application.ApplicationService;
import com.flowinter.application.application.HRWorkItemService;
import com.flowinter.application.application.InterviewerAssignmentService;
import com.flowinter.application.domain.Application;
import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.application.domain.ApplicationStage;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles({"test", "demo"})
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
        assertThat(applicationService.calculateHoursInCurrentStage(riskApplication.getId())).isEqualTo(73);
        assertThat(hrWorkItemService.countPending(riskApplication.getId())).isEqualTo(3);
        assertThat(interviewerAssignmentService.isAssigned(riskApplication.getId())).isFalse();
        assertThat(applicationOperationQueryService.findActiveApplications())
                .extracting(ApplicationOperationSummary::candidateName)
                .containsExactlyInAnyOrder("김지원", "박민수", "이서연", "최유진")
                .doesNotContain("윤종료");

        demoFixtureInitializer.run(new DefaultApplicationArguments());

        assertThat(candidateRepository.count()).isEqualTo(5);
        assertThat(jobRepository.count()).isEqualTo(2);
        assertThat(applicationRepository.count()).isEqualTo(5);
        assertThat(hrWorkItemService.countPending(riskApplication.getId())).isEqualTo(3);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
