package com.chebh.p2p.api.purchasing.dto;

import com.chebh.p2p.domain.purchasing.PurchaseOrderStatus;
import com.chebh.p2p.infrastructure.persistence.PurchaseOrderJpaEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
		UUID id, UUID requisitionId, String supplierName, String createdBy,
		PurchaseOrderStatus status, List<LineResponse> lines, BigDecimal total,
		String currency, Instant createdAt, Instant updatedAt, long version) {
	public static PurchaseOrderResponse from(PurchaseOrderJpaEntity entity) {
		List<LineResponse> lines = entity.getLines().stream()
				.map(line -> new LineResponse(line.getSourceLineId(), line.getDescription(),
						line.getQuantity(), line.getUnitPrice(), line.getCurrency(),
						line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity()))))
				.toList();
		BigDecimal total = lines.stream().map(LineResponse::total).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new PurchaseOrderResponse(entity.getId(), entity.getRequisitionId(), entity.getSupplierName(),
				entity.getCreatedBy(), entity.getStatus(), lines, total,
				lines.get(0).currency(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getVersion());
	}
	public record LineResponse(UUID id, String description, int quantity, BigDecimal unitPrice,
			String currency, BigDecimal total) {}
}
