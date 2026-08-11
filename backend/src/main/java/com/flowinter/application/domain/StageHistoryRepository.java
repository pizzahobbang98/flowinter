package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StageHistoryRepository extends JpaRepository<StageHistory, UUID> {
}
