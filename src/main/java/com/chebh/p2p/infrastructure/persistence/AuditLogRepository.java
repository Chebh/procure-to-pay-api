package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogJpaEntity, UUID> {
	List<AuditLogJpaEntity> findAllByEntityTypeAndEntityIdOrderByOccurredAtAsc(String entityType, UUID entityId);
}
