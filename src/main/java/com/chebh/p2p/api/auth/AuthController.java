package com.chebh.p2p.api.auth;

import com.chebh.p2p.api.auth.dto.BootstrapRequest;
import com.chebh.p2p.api.auth.dto.LoginRequest;
import com.chebh.p2p.api.auth.dto.RegisterRequest;
import com.chebh.p2p.api.auth.dto.TokenResponse;
import com.chebh.p2p.api.auth.dto.UserResponse;
import com.chebh.p2p.application.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {
	private final AuthService auth;
	public AuthController(AuthService auth) { this.auth = auth; }

	@PostMapping("/register")
	@Operation(summary = "Register a requester account")
	public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(
				UserResponse.from(auth.registerRequester(request.username(), request.password())));
	}

	@PostMapping("/bootstrap")
	@Operation(summary = "Create the first administrator using the configured bootstrap token")
	public ResponseEntity<UserResponse> bootstrap(
			@RequestHeader("X-Bootstrap-Token") String bootstrapToken,
			@Valid @RequestBody BootstrapRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(
				auth.bootstrapAdmin(bootstrapToken, request.username(), request.password())));
	}

	@PostMapping("/login")
	@Operation(summary = "Authenticate and receive a signed JWT")
	public TokenResponse login(@Valid @RequestBody LoginRequest request) {
		AuthService.Token token = auth.issueToken(request.username(), request.password());
		return new TokenResponse(token.accessToken(), "Bearer", token.expiresAt(),
				token.username(), token.roles());
	}
}
