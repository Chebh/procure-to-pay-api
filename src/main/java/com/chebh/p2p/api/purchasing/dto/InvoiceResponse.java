package com.chebh.p2p.api.purchasing.dto;

import com.chebh.p2p.domain.purchasing.InvoiceStatus;
import com.chebh.p2p.infrastructure.persistence.InvoiceJpaEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(
		UUID id, UUID purchaseOrderId, String invoiceNumber, Instant receivedAt,
		InvoiceStatus status, String matchResult, List<LineResponse> lines, long version) {
	public static InvoiceResponse from(InvoiceJpaEntity entity) {
		return new InvoiceResponse(entity.getId(), entity.getPurchaseOrderId(), entity.getInvoiceNumber(),
				entity.getReceivedAt(), entity.getStatus(), entity.getMatchResult(),
				entity.getLines().stream().map(line -> new LineResponse(line.getPurchaseOrderLineId(),
						line.getQuantity(), line.getUnitPrice(), line.getCurrency())).toList(),
				entity.getVersion());
	}
	public record LineResponse(UUID purchaseOrderLineId, int quantity, BigDecimal unitPrice, String currency) {}
}
