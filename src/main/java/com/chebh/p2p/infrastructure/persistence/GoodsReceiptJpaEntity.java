package com.chebh.p2p.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "goods_receipts")
public class GoodsReceiptJpaEntity {
	@Id
	private UUID id;
	@Column(name = "purchase_order_id", nullable = false)
	private UUID purchaseOrderId;
	@Column(name = "received_by", nullable = false, length = 255)
	private String receivedBy;
	@Column(name = "received_at", nullable = false)
	private Instant receivedAt;
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "goods_receipt_lines", joinColumns = @JoinColumn(name = "goods_receipt_id"))
	@OrderColumn(name = "line_order")
	private List<LineValue> lines = new ArrayList<>();
	protected GoodsReceiptJpaEntity() {}
	public static GoodsReceiptJpaEntity create(UUID id, UUID poId, String actor, Instant at, List<LineValue> lines) {
		GoodsReceiptJpaEntity entity = new GoodsReceiptJpaEntity();
		entity.id = id; entity.purchaseOrderId = poId; entity.receivedBy = actor; entity.receivedAt = at;
		entity.lines.addAll(lines);
		return entity;
	}
	public UUID getId() { return id; }
	public UUID getPurchaseOrderId() { return purchaseOrderId; }
	public Instant getReceivedAt() { return receivedAt; }
	public List<LineValue> getLines() { return List.copyOf(lines); }
	@Embeddable
	public static class LineValue {
		@Column(name = "purchase_order_line_id", nullable = false)
		private UUID purchaseOrderLineId;
		@Column(nullable = false)
		private int quantity;
		protected LineValue() {}
		public LineValue(UUID lineId, int quantity) { this.purchaseOrderLineId = lineId; this.quantity = quantity; }
		public UUID getPurchaseOrderLineId() { return purchaseOrderLineId; }
		public int getQuantity() { return quantity; }
	}
}
