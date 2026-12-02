package com.chebh.p2p.infrastructure.persistence;

import com.chebh.p2p.domain.purchasing.InvoiceStatus;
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
@Table(name = "invoices")
public class InvoiceJpaEntity {
	@Id
	private UUID id;
	@Column(name = "purchase_order_id", nullable = false)
	private UUID purchaseOrderId;
	@Column(name = "invoice_number", nullable = false, length = 100)
	private String invoiceNumber;
	@Column(name = "received_by", nullable = false, length = 255)
	private String receivedBy;
	@Column(name = "received_at", nullable = false)
	private Instant receivedAt;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private InvoiceStatus status;
	@Column(name = "match_result", length = 40)
	private String matchResult;
	@Version
	@Column(nullable = false)
	private long version;
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "invoice_lines", joinColumns = @JoinColumn(name = "invoice_id"))
	@OrderColumn(name = "line_order")
	private List<LineValue> lines = new ArrayList<>();
	protected InvoiceJpaEntity() {}
	public static InvoiceJpaEntity create(UUID id, UUID poId, String invoiceNumber, String actor,
			Instant receivedAt, List<LineValue> lines) {
		InvoiceJpaEntity entity = new InvoiceJpaEntity();
		entity.id = id; entity.purchaseOrderId = poId; entity.invoiceNumber = invoiceNumber;
		entity.receivedBy = actor; entity.receivedAt = receivedAt; entity.status = InvoiceStatus.RECEIVED;
		entity.lines.addAll(lines);
		return entity;
	}
	public void recordMatch(InvoiceStatus status, String result) {
		this.status = status; this.matchResult = result;
	}
	public void approvePayment() { this.status = InvoiceStatus.APPROVED_FOR_PAYMENT; }
	public UUID getId() { return id; }
	public UUID getPurchaseOrderId() { return purchaseOrderId; }
	public String getInvoiceNumber() { return invoiceNumber; }
	public Instant getReceivedAt() { return receivedAt; }
	public InvoiceStatus getStatus() { return status; }
	public String getMatchResult() { return matchResult; }
	public long getVersion() { return version; }
	public List<LineValue> getLines() { return List.copyOf(lines); }
	@Embeddable
	public static class LineValue {
		@Column(name = "purchase_order_line_id", nullable = false)
		private UUID purchaseOrderLineId;
		@Column(nullable = false)
		private int quantity;
		@Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
		private BigDecimal unitPrice;
		@Column(nullable = false, length = 3)
		private String currency;
		protected LineValue() {}
		public LineValue(UUID lineId, int quantity, BigDecimal unitPrice, String currency) {
			this.purchaseOrderLineId = lineId; this.quantity = quantity;
			this.unitPrice = unitPrice; this.currency = currency;
		}
		public UUID getPurchaseOrderLineId() { return purchaseOrderLineId; }
		public int getQuantity() { return quantity; }
		public BigDecimal getUnitPrice() { return unitPrice; }
		public String getCurrency() { return currency; }
	}
}
