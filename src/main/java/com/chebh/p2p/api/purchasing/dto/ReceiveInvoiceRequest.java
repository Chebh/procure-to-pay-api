package com.chebh.p2p.api.purchasing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ReceiveInvoiceRequest(
		@NotNull UUID purchaseOrderId,
		@NotBlank @Size(max = 100) String invoiceNumber,
		@NotEmpty List<@NotNull @Valid LineRequest> lines) {
	public record LineRequest(
			@NotNull UUID purchaseOrderLineId,
			@Positive int quantity,
			@NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal unitPrice,
			@NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
	}
}
