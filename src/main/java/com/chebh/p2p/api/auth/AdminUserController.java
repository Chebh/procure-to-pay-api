package com.chebh.p2p.api.auth;

import com.chebh.p2p.api.auth.dto.CreateUserRequest;
import com.chebh.p2p.api.auth.dto.UserResponse;
import com.chebh.p2p.application.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User Administration")
public class AdminUserController {
	private final AuthService auth;
	public AdminUserController(AuthService auth) { this.auth = auth; }

	@GetMapping
	@Operation(summary = "List users without exposing password hashes")
	public List<UserResponse> list() {
		return auth.listUsers().stream().map(UserResponse::from).toList();
	}

	@PostMapping
	@Operation(summary = "Create an account and assign a role")
	public org.springframework.http.ResponseEntity<UserResponse> create(
			@Valid @RequestBody CreateUserRequest request) {
		try {
			return org.springframework.http.ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(
					auth.createManagedUser(request.username(), request.password(), request.role())));
		} catch (org.springframework.dao.DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already registered", exception);
		}
	}
}
