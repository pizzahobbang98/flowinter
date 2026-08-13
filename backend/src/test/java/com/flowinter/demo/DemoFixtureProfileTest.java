package com.flowinter.demo;

import com.flowinter.application.domain.ApplicationRepository;
import com.flowinter.candidate.domain.CandidateRepository;
import com.flowinter.job.domain.JobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(DemoFixtureInitializer.class)
class DemoFixtureProfileTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private JobRepository jobRepository;

    @Test
    void doesNotRegisterOrCreateDemoDataOutsideTheDemoProfile() {
        assertThat(applicationContext.getBeansOfType(DemoFixtureInitializer.class)).isEmpty();
        assertThat(applicationRepository.count()).isZero();
        assertThat(candidateRepository.count()).isZero();
        assertThat(jobRepository.count()).isZero();
    }
}
