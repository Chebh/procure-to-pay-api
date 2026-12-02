package com.chebh.p2p.application.requisition;

import com.chebh.p2p.domain.audit.AuditLog;
import com.chebh.p2p.domain.common.AuditAction;
import com.chebh.p2p.domain.common.ForbiddenOperationException;
import com.chebh.p2p.domain.common.ResourceNotFoundException;
import com.chebh.p2p.domain.requisition.Requisition;
import com.chebh.p2p.domain.requisition.RequisitionLine;
import com.chebh.p2p.infrastructure.persistence.AuditLogRepository;
import com.chebh.p2p.infrastructure.persistence.AuditLogJpaEntity;
import com.chebh.p2p.infrastructure.persistence.RequisitionJpaEntity;
import com.chebh.p2p.infrastructure.persistence.RequisitionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class RequisitionService {

	private final RequisitionRepository requisitions;
	private final AuditLogRepository auditLogs;
	private final Clock clock;

	public RequisitionService(
			RequisitionRepository requisitions, AuditLogRepository auditLogs, Clock clock) {
		this.requisitions = requisitions;
		this.auditLogs = auditLogs;
		this.clock = clock;
	}

	@Transactional
	public Requisition create(CreateRequisitionCommand command) {
		Instant now = clock.instant();
		List<RequisitionLine> lines = command.lines().stream()
				.map(line -> new RequisitionLine(line.description(), line.quantity(), line.unitPrice()))
				.toList();
		Requisition requisition = Requisition.create(
				command.requesterId(), command.description(), lines, now);
		Requisition saved = requisitions.saveAndFlush(RequisitionJpaEntity.from(requisition)).toDomain();
		recordAudit(saved, command.requesterId(), AuditAction.CREATED, "Requisition created", null, "DRAFT", now);
		return saved;
	}

	@Transactional
	public Requisition edit(UUID id, String requesterId, long expectedVersion, CreateRequisitionCommand command) {
		RequisitionJpaEntity entity = findEntity(id);
		Requisition current = entity.toDomain();
		if (!current.requesterId().equals(requesterId)) {
			throw new ForbiddenOperationException("Only the requisition owner can edit it");
		}
		if (current.version() != expectedVersion) {
			throw new OptimisticLockingFailureException("Requisition version is stale");
		}
		Instant now = clock.instant();
		List<RequisitionLine> lines = command.lines().stream()
				.map(line -> new RequisitionLine(line.description(), line.quantity(), line.unitPrice()))
				.toList();
		Requisition updated = current.editDraft(command.description(), lines, now);
		entity.updateFrom(updated);
		Requisition saved = requisitions.saveAndFlush(entity).toDomain();
		recordAudit(saved, requesterId, AuditAction.UPDATED, "Requisition updated", "DRAFT", "DRAFT", now);
		return saved;
	}

	@Transactional(readOnly = true)
	public Page<Requisition> list(String requesterId, boolean canViewAll, Pageable pageable) {
		Page<RequisitionJpaEntity> page = canViewAll
				? requisitions.findAllByOrderByCreatedAtDesc(pageable)
				: requisitions.findAllByRequesterIdOrderByCreatedAtDesc(requesterId, pageable);
		return page.map(RequisitionJpaEntity::toDomain);
	}

	@Transactional(readOnly = true)
	public Requisition get(UUID id, String requesterId, boolean canViewAll) {
		Requisition requisition = find(id);
		if (!canViewAll && !requisition.requesterId().equals(requesterId)) {
			throw new ForbiddenOperationException("You cannot access this requisition");
		}
		return requisition;
	}

	@Transactional
	public Requisition submit(UUID id, String requesterId) {
		RequisitionJpaEntity entity = findEntity(id);
		Requisition requisition = entity.toDomain();
		if (!requisition.requesterId().equals(requesterId)) {
			throw new ForbiddenOperationException("Only the requisition owner can submit it");
		}
		Instant now = clock.instant();
		AuditAction action = requisition.submit(now);
		entity.updateFrom(requisition);
		Requisition saved = requisitions.saveAndFlush(entity).toDomain();
		recordAudit(saved, requesterId, action, "Requisition submitted", "DRAFT", "SUBMITTED", now);
		return saved;
	}

	@Transactional
	public Requisition decide(UUID id, String approverId, boolean approved, String comment) {
		RequisitionJpaEntity entity = findEntity(id);
		Requisition requisition = entity.toDomain();
		if (requisition.requesterId().equals(approverId)) {
			throw new ForbiddenOperationException("Requesters cannot approve their own requisitions");
		}
		Instant now = clock.instant();
		AuditAction action = requisition.decide(approved, comment, now);
		entity.updateFrom(requisition);
		Requisition saved = requisitions.saveAndFlush(entity).toDomain();
		String details = approved ? "Requisition approved" : "Requisition rejected: " + comment.trim();
		recordAudit(saved, approverId, action, details, "SUBMITTED", approved ? "APPROVED" : "REJECTED", now);
		return saved;
	}

	private Requisition find(UUID id) {
		return findEntity(id).toDomain();
	}

	private RequisitionJpaEntity findEntity(UUID id) {
		return requisitions.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Requisition not found"));
	}

	private void recordAudit(
			Requisition requisition, String actor, AuditAction action, String details,
			String oldStatus, String newStatus, Instant occurredAt) {
		auditLogs.save(AuditLogJpaEntity.from(
				AuditLog.record(requisition.id(), "REQUISITION", requisition.id().value(),
						oldStatus, newStatus, actor, action, occurredAt, details)));
	}
}
