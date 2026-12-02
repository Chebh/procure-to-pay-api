package com.chebh.p2p.infrastructure.persistence;

import com.chebh.p2p.domain.common.Money;
import com.chebh.p2p.domain.requisition.Requisition;
import com.chebh.p2p.domain.requisition.RequisitionId;
import com.chebh.p2p.domain.requisition.RequisitionLine;
import com.chebh.p2p.domain.requisition.RequisitionStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.persistence.JoinColumn;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "requisitions")
public class RequisitionJpaEntity {

	@Id
	private UUID id;

	@Column(name = "requester_id", nullable = false, length = 255)
	private String requesterId;

	@Column(nullable = false, length = 500)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private RequisitionStatus status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "decision_comment", length = 500)
	private String decisionComment;

	@Version
	@Column(nullable = false)
	private long version;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "requisition_lines", joinColumns = @JoinColumn(name = "requisition_id"))
	@OrderColumn(name = "line_order")
	private List<LineValue> lines = new ArrayList<>();

	protected RequisitionJpaEntity() {
	}

	public static RequisitionJpaEntity from(Requisition requisition) {
		RequisitionJpaEntity entity = new RequisitionJpaEntity();
		entity.updateFrom(requisition);
		return entity;
	}

	public void updateFrom(Requisition requisition) {
		id = requisition.id().value();
		requesterId = requisition.requesterId();
		description = requisition.description();
		status = requisition.status();
		createdAt = requisition.createdAt();
		updatedAt = requisition.updatedAt();
		decisionComment = requisition.decisionComment();
		lines.clear();
		for (RequisitionLine line : requisition.lines()) {
			lines.add(new LineValue(line.description(), line.quantity(),
					line.unitPrice().amount(), line.unitPrice().currency()));
		}
	}

	public Requisition toDomain() {
		List<RequisitionLine> domainLines = lines.stream()
				.map(line -> new RequisitionLine(
						line.description, line.quantity, new Money(line.unitPrice, line.currency)))
				.toList();
		return Requisition.restore(new RequisitionId(id), requesterId, description, domainLines,
				status, createdAt, updatedAt, decisionComment, version);
	}

	@Embeddable
	public static class LineValue {

		@Column(nullable = false, length = 500)
		private String description;

		@Column(nullable = false)
		private int quantity;

		@Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
		private BigDecimal unitPrice;

		@Column(nullable = false, length = 3)
		private String currency;

		protected LineValue() {
		}

		private LineValue(String description, int quantity, BigDecimal unitPrice, String currency) {
			this.description = description;
			this.quantity = quantity;
			this.unitPrice = unitPrice;
			this.currency = currency;
		}
	}
}
