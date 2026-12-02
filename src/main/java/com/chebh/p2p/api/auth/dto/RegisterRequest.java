package com.chebh.p2p.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Size(max = 255) String username,
		@NotBlank @Size(min = 12, max = 72) String password) {
}
