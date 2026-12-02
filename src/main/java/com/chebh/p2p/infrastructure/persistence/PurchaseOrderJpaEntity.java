package com.chebh.p2p.infrastructure.persistence;

import com.chebh.p2p.domain.purchasing.PurchaseOrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrderJpaEntity {
	@Id
	private UUID id;
	@Column(name = "requisition_id", nullable = false, unique = true)
	private UUID requisitionId;
	@Column(name = "supplier_name", nullable = false, length = 255)
	private String supplierName;
	@Column(name = "created_by", nullable = false, length = 255)
	private String createdBy;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private PurchaseOrderStatus status;
	@Version
	@Column(nullable = false)
	private long version;
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "purchase_order_lines", joinColumns = @JoinColumn(name = "purchase_order_id"))
	@OrderColumn(name = "line_order")
	private List<LineValue> lines = new ArrayList<>();

	protected PurchaseOrderJpaEntity() {}

	public static PurchaseOrderJpaEntity create(
			UUID id, UUID requisitionId, String supplier, String buyer, Instant now,
			List<LineValue> lines) {
		PurchaseOrderJpaEntity entity = new PurchaseOrderJpaEntity();
		entity.id = id;
		entity.requisitionId = requisitionId;
		entity.supplierName = supplier;
		entity.createdBy = buyer;
		entity.createdAt = now;
		entity.updatedAt = now;
		entity.status = PurchaseOrderStatus.DRAFT;
		entity.lines.addAll(lines);
		return entity;
	}

	public void changeStatus(PurchaseOrderStatus status, Instant now) {
		this.status = status;
		this.updatedAt = now;
	}

	public UUID getId() { return id; }
	public UUID getRequisitionId() { return requisitionId; }
	public String getSupplierName() { return supplierName; }
	public String getCreatedBy() { return createdBy; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public PurchaseOrderStatus getStatus() { return status; }
	public long getVersion() { return version; }
	public List<LineValue> getLines() { return List.copyOf(lines); }

	@Embeddable
	public static class LineValue {
		@Column(name = "source_line_id", nullable = false)
		private UUID sourceLineId;
		@Column(nullable = false, length = 500)
		private String description;
		@Column(nullable = false)
		private int quantity;
		@Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
		private BigDecimal unitPrice;
		@Column(nullable = false, length = 3)
		private String currency;
		protected LineValue() {}
		public LineValue(UUID sourceLineId, String description, int quantity, BigDecimal unitPrice, String currency) {
			this.sourceLineId = sourceLineId;
			this.description = description;
			this.quantity = quantity;
			this.unitPrice = unitPrice;
			this.currency = currency;
		}
		public UUID getSourceLineId() { return sourceLineId; }
		public String getDescription() { return description; }
		public int getQuantity() { return quantity; }
		public BigDecimal getUnitPrice() { return unitPrice; }
		public String getCurrency() { return currency; }
	}
}
