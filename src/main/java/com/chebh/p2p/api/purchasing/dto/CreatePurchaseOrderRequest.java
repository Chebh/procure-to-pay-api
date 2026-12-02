package com.chebh.p2p.api.purchasing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreatePurchaseOrderRequest(
		@NotNull UUID requisitionId,
		@NotBlank @Size(max = 255) String supplierName) {
}
