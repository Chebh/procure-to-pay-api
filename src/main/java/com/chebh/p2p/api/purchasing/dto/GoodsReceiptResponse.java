package com.chebh.p2p.api.purchasing.dto;

import com.chebh.p2p.infrastructure.persistence.GoodsReceiptJpaEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GoodsReceiptResponse(UUID id, UUID purchaseOrderId, Instant receivedAt, List<LineResponse> lines) {
	public static GoodsReceiptResponse from(GoodsReceiptJpaEntity entity) {
		return new GoodsReceiptResponse(entity.getId(), entity.getPurchaseOrderId(), entity.getReceivedAt(),
				entity.getLines().stream().map(line -> new LineResponse(
						line.getPurchaseOrderLineId(), line.getQuantity())).toList());
	}
	public record LineResponse(UUID purchaseOrderLineId, int quantity) {}
}
