package com.chebh.p2p.api.auth.dto;

import java.time.Instant;
import java.util.List;

public record TokenResponse(String accessToken, String tokenType, Instant expiresAt, String username, List<String> roles) {
}
