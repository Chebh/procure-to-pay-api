package com.chebh.p2p.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
		@NotBlank @Size(max = 255) String username,
		@NotBlank @Size(min = 12, max = 72) String password,
		@NotBlank @Pattern(regexp = "REQUESTER|APPROVER|MANAGER|BUYER|FINANCE|ADMIN|AUDITOR") String role) {
}
