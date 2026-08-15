package com.flowinter.application.domain;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class InterviewerProfileRepositoryTest {

    @Autowired
    private InterviewerProfileRepository interviewerProfileRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesProfileWithoutGoogleCalendarIdUsingExistingConstructor() {
        InterviewerProfile savedProfile = interviewerProfileRepository.saveAndFlush(new InterviewerProfile(
                "Interviewer", "no-calendar@example.test", "Platform", "Backend Engineer", true
        ));
        entityManager.clear();

        InterviewerProfile foundProfile = interviewerProfileRepository.findById(savedProfile.getId()).orElseThrow();

        assertThat(foundProfile.getGoogleCalendarId()).isNull();
    }

    @Test
    void savesAndRetrievesConfiguredGoogleCalendarId() {
        InterviewerProfile profile = new InterviewerProfile(
                "Interviewer", "calendar@example.test", "Platform", "Backend Engineer", true
        );
        profile.configureGoogleCalendar("calendar-id-for-test@example.test");

        InterviewerProfile savedProfile = interviewerProfileRepository.saveAndFlush(profile);
        entityManager.clear();

        InterviewerProfile foundProfile = interviewerProfileRepository.findById(savedProfile.getId()).orElseThrow();

        assertThat(foundProfile.getGoogleCalendarId()).isEqualTo("calendar-id-for-test@example.test");
    }
}
