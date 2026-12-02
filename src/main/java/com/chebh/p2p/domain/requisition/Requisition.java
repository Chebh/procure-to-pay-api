package com.chebh.p2p.domain.requisition;

import com.chebh.p2p.domain.common.AuditAction;
import com.chebh.p2p.domain.common.DomainException;
import com.chebh.p2p.domain.common.Money;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class Requisition {

	private final RequisitionId id;
	private final String requesterId;
	private final String description;
	private final List<RequisitionLine> lines;
	private final Instant createdAt;
	private RequisitionStatus status;
	private Instant updatedAt;
	private String decisionComment;
	private final long version;

	private Requisition(
			RequisitionId id,
			String requesterId,
			String description,
			List<RequisitionLine> lines,
			RequisitionStatus status,
			Instant createdAt,
			Instant updatedAt,
			String decisionComment,
			long version) {
		this.id = Objects.requireNonNull(id);
		this.requesterId = requireText(requesterId, "Requester is required", 255);
		this.description = requireText(description, "Description is required", 500);
		this.lines = List.copyOf(lines);
		if (this.lines.isEmpty()) {
			throw new DomainException("A requisition must contain at least one line");
		}
		this.status = Objects.requireNonNull(status);
		this.createdAt = Objects.requireNonNull(createdAt);
		this.updatedAt = Objects.requireNonNull(updatedAt);
		this.decisionComment = decisionComment;
		this.version = version;
		total();
	}

	public static Requisition create(
			String requesterId, String description, List<RequisitionLine> lines, Instant now) {
		return new Requisition(RequisitionId.generate(), requesterId, description, lines,
				RequisitionStatus.DRAFT, now, now, null, 0);
	}

	public static Requisition restore(
			RequisitionId id,
			String requesterId,
			String description,
			List<RequisitionLine> lines,
			RequisitionStatus status,
			Instant createdAt,
			Instant updatedAt,
			String decisionComment,
			long version) {
		return new Requisition(id, requesterId, description, lines, status,
				createdAt, updatedAt, decisionComment, version);
	}

	public Requisition editDraft(String description, List<RequisitionLine> lines, Instant now) {
		if (status != RequisitionStatus.DRAFT) {
			throw new DomainException("Only draft requisitions can be edited");
		}
		return new Requisition(id, requesterId, description, lines, status,
				createdAt, now, decisionComment, version);
	}

	public AuditAction submit(Instant now) {
		if (status != RequisitionStatus.DRAFT) {
			throw new DomainException("Only draft requisitions can be submitted");
		}
		status = RequisitionStatus.SUBMITTED;
		updatedAt = Objects.requireNonNull(now);
		return AuditAction.SUBMITTED;
	}

	public AuditAction decide(boolean approved, String comment, Instant now) {
		if (status != RequisitionStatus.SUBMITTED) {
			throw new DomainException("Only submitted requisitions can be decided");
		}
		String normalizedComment = comment == null ? "" : comment.trim();
		if (!approved && normalizedComment.isEmpty()) {
			throw new DomainException("A rejection comment is required");
		}
		if (normalizedComment.length() > 500) {
			throw new DomainException("Decision comment cannot exceed 500 characters");
		}
		status = approved ? RequisitionStatus.APPROVED : RequisitionStatus.REJECTED;
		decisionComment = normalizedComment.isEmpty() ? null : normalizedComment;
		updatedAt = Objects.requireNonNull(now);
		return approved ? AuditAction.APPROVED : AuditAction.REJECTED;
	}

	public Money total() {
		Money result = lines.get(0).total();
		for (int index = 1; index < lines.size(); index++) {
			result = result.add(lines.get(index).total());
		}
		return result;
	}

	private static String requireText(String value, String message, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new DomainException(message);
		}
		String normalized = value.trim();
		if (normalized.length() > maxLength) {
			throw new DomainException(message + " cannot exceed " + maxLength + " characters");
		}
		return normalized;
	}

	public RequisitionId id() { return id; }
	public String requesterId() { return requesterId; }
	public String description() { return description; }
	public List<RequisitionLine> lines() { return lines; }
	public RequisitionStatus status() { return status; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public String decisionComment() { return decisionComment; }
	public long version() { return version; }
}
