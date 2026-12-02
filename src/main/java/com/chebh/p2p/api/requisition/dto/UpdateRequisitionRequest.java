package com.chebh.p2p.api.requisition.dto;

import com.chebh.p2p.api.requisition.dto.CreateRequisitionRequest.LineRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateRequisitionRequest(
		@NotBlank @Size(max = 500) String description,
		@NotEmpty @Size(max = 100) List<@NotNull @Valid LineRequest> lines,
		@NotNull @PositiveOrZero Long version) {
}
