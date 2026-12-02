package com.chebh.p2p.api.audit;

import com.chebh.p2p.domain.common.AuditAction;
import com.chebh.p2p.infrastructure.persistence.AuditLogJpaEntity;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
		UUID id, String entityType, UUID entityId, String actorId, AuditAction action,
		String oldStatus, String newStatus, Instant occurredAt, String details) {
	public static AuditEventResponse from(AuditLogJpaEntity entity) {
		return new AuditEventResponse(entity.getId(), entity.getEntityType(), entity.getEntityId(),
				entity.getActorId(), entity.getAction(), entity.getOldStatus(), entity.getNewStatus(),
				entity.getOccurredAt(), entity.getDetails());
	}
}
