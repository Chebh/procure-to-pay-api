package com.chebh.p2p.api.requisition.dto;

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

public record CreateRequisitionRequest(
		@NotBlank @Size(max = 500) String description,
		@NotEmpty @Size(max = 100) List<@NotNull @Valid LineRequest> lines) {

	public record LineRequest(
			@NotBlank @Size(max = 500) String description,
			@Positive int quantity,
			@NotNull @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal unitPrice,
			@NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
	}
}
