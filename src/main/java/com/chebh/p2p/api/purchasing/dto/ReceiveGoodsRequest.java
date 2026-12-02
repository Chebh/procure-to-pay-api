package com.chebh.p2p.api.purchasing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

public record ReceiveGoodsRequest(
		@NotNull UUID purchaseOrderId,
		@NotEmpty List<@NotNull @Valid LineRequest> lines) {
	public record LineRequest(@NotNull UUID purchaseOrderLineId, @Positive int quantity) {
	}
}
