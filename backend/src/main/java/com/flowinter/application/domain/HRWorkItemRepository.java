package com.flowinter.application.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HRWorkItemRepository extends JpaRepository<HRWorkItem, UUID> {

    long countByApplicationIdAndStatus(UUID applicationId, HRWorkItemStatus status);

    List<HRWorkItem> findByApplicationIdAndStatusOrderByCreatedAtAscIdAsc(
            UUID applicationId,
            HRWorkItemStatus status
    );

    boolean existsByApplicationIdAndTypeAndStatus(
            UUID applicationId,
            String type,
            HRWorkItemStatus status
    );
}
