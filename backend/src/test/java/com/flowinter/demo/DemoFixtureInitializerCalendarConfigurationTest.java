package com.flowinter.demo;

import com.flowinter.application.domain.InterviewerProfileRepository;
import jakarta.persistence.EntityManager;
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
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles({"test", "demo"})
@TestPropertySource(properties = {
        "spring.sql.init.mode=never",
        "spring.datasource.url=jdbc:h2:mem:flowinter_calendar_configuration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "flowinter.calendar.backend-lead-id=fake-backend-lead-calendar-id",
        "flowinter.calendar.backend-senior-id=fake-backend-senior-calendar-id",
        "flowinter.calendar.ai-lead-id=fake-ai-lead-calendar-id",
        "flowinter.calendar.ml-engineer-id=fake-ml-engineer-calendar-id"
})
@Import({DemoFixtureInitializer.class, DemoFixtureInitializerCalendarConfigurationTest.FixedClockConfiguration.class})
class DemoFixtureInitializerCalendarConfigurationTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-13T00:00:00Z");

    @Autowired
    private DemoFixtureInitializer demoFixtureInitializer;

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void configuresGoogleCalendarsForConfiguredDemoInterviewersIncludingExistingProfile() throws Exception {
        var existingProfile = interviewerProfileRepository.findByEmail("demo.backend.lead@flowinter.test")
                .orElseThrow();
        UUID existingProfileId = existingProfile.getId();
        existingProfile.configureGoogleCalendar(null);
        interviewerProfileRepository.saveAndFlush(existingProfile);
        entityManager.clear();

        demoFixtureInitializer.run(new DefaultApplicationArguments());
        entityManager.flush();
        entityManager.clear();

        assertThat(interviewerProfileRepository.findByEmail("demo.backend.lead@flowinter.test"))
                .hasValueSatisfying(profile -> {
                    assertThat(profile.getId()).isEqualTo(existingProfileId);
                    assertThat(profile.getGoogleCalendarId()).isEqualTo("fake-backend-lead-calendar-id");
                });
        assertThat(interviewerProfileRepository.count()).isEqualTo(13);
        assertThat(interviewerProfileRepository.findByEmail("demo.backend.senior@flowinter.test"))
                .hasValueSatisfying(profile -> assertThat(profile.getGoogleCalendarId())
                        .isEqualTo("fake-backend-senior-calendar-id"));
        assertThat(interviewerProfileRepository.findByEmail("demo.ai.lead@flowinter.test"))
                .hasValueSatisfying(profile -> assertThat(profile.getGoogleCalendarId())
                        .isEqualTo("fake-ai-lead-calendar-id"));
        assertThat(interviewerProfileRepository.findByEmail("demo.ml.engineer@flowinter.test"))
                .hasValueSatisfying(profile -> assertThat(profile.getGoogleCalendarId())
                        .isEqualTo("fake-ml-engineer-calendar-id"));
        assertThat(interviewerProfileRepository.findByEmail("demo.backend.engineer@flowinter.test"))
                .hasValueSatisfying(profile -> assertThat(profile.getGoogleCalendarId()).isNull());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }
}
