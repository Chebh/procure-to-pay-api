package com.chebh.p2p.api.auth.dto;

import com.chebh.p2p.infrastructure.persistence.AppUserJpaEntity;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String username, String role, boolean enabled, Instant createdAt) {
	public static UserResponse from(AppUserJpaEntity user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getRole(),
				user.isEnabled(), user.getCreatedAt());
	}
}
