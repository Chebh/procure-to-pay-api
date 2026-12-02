package com.chebh.p2p.domain.audit;

import com.chebh.p2p.domain.common.AuditAction;
import com.chebh.p2p.domain.requisition.RequisitionId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AuditLog(
		UUID id,
		RequisitionId requisitionId,
		String entityType,
		UUID entityId,
		String oldStatus,
		String newStatus,
		String actorId,
		AuditAction action,
		Instant occurredAt,
		String details) {

	public AuditLog {
		Objects.requireNonNull(id);
		Objects.requireNonNull(requisitionId);
		Objects.requireNonNull(entityType);
		Objects.requireNonNull(entityId);
		Objects.requireNonNull(actorId);
		Objects.requireNonNull(action);
		Objects.requireNonNull(occurredAt);
	}

	public static AuditLog record(
			RequisitionId requisitionId, String actorId, AuditAction action, Instant occurredAt, String details) {
		return record(requisitionId, "REQUISITION", requisitionId.value(), null, null,
				actorId, action, occurredAt, details);
	}

	public static AuditLog record(
			RequisitionId requisitionId, String entityType, UUID entityId,
			String oldStatus, String newStatus, String actorId,
			AuditAction action, Instant occurredAt, String details) {
		return new AuditLog(UUID.randomUUID(), requisitionId, entityType, entityId,
				oldStatus, newStatus, actorId, action, occurredAt, details);
	}
}
