package com.flowinter.candidate.domain;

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
class CandidateRepositoryTest {

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsCandidate() {
        Candidate candidate = new Candidate("김지원", "j.support@example.test");

        Candidate savedCandidate = candidateRepository.saveAndFlush(candidate);
        entityManager.clear();
        Candidate foundCandidate = candidateRepository.findById(savedCandidate.getId()).orElseThrow();

        assertThat(foundCandidate.getId()).isEqualTo(savedCandidate.getId());
        assertThat(foundCandidate.getName()).isEqualTo("김지원");
        assertThat(foundCandidate.getEmail()).isEqualTo("j.support@example.test");
        assertThat(foundCandidate.getCreatedAt()).isNotNull();
        assertThat(foundCandidate.getUpdatedAt()).isNotNull();
    }
}
