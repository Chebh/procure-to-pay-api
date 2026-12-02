package com.chebh.p2p.infrastructure.persistence;

import com.chebh.p2p.domain.audit.AuditLog;
import com.chebh.p2p.domain.common.AuditAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLogJpaEntity {

	@Id
	private UUID id;

	@Column(name = "requisition_id", nullable = false)
	private UUID requisitionId;

	@Column(name = "entity_type", nullable = false, length = 40)
	private String entityType;

	@Column(name = "entity_id", nullable = false)
	private UUID entityId;

	@Column(name = "old_status", length = 40)
	private String oldStatus;

	@Column(name = "new_status", length = 40)
	private String newStatus;

	@Column(name = "actor_id", nullable = false, length = 255)
	private String actorId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditAction action;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(length = 1000)
	private String details;

	protected AuditLogJpaEntity() {
	}

	public static AuditLogJpaEntity from(AuditLog auditLog) {
		AuditLogJpaEntity entity = new AuditLogJpaEntity();
		entity.id = auditLog.id();
		entity.requisitionId = auditLog.requisitionId().value();
		entity.entityType = auditLog.entityType();
		entity.entityId = auditLog.entityId();
		entity.oldStatus = auditLog.oldStatus();
		entity.newStatus = auditLog.newStatus();
		entity.actorId = auditLog.actorId();
		entity.action = auditLog.action();
		entity.occurredAt = auditLog.occurredAt();
		entity.details = auditLog.details();
		return entity;
	}

	public UUID getId() { return id; }
	public UUID getRequisitionId() { return requisitionId; }
	public String getEntityType() { return entityType; }
	public UUID getEntityId() { return entityId; }
	public String getActorId() { return actorId; }
	public AuditAction getAction() { return action; }
	public Instant getOccurredAt() { return occurredAt; }
	public String getOldStatus() { return oldStatus; }
	public String getNewStatus() { return newStatus; }
	public String getDetails() { return details; }
}
