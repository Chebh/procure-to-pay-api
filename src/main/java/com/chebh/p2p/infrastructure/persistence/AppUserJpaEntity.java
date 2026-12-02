package com.chebh.p2p.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class AppUserJpaEntity {
	@Id
	private UUID id;
	@Column(nullable = false, unique = true, length = 255)
	private String username;
	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;
	@Column(nullable = false, length = 20)
	private String role;
	@Column(nullable = false)
	private boolean enabled;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	protected AppUserJpaEntity() {}
	public static AppUserJpaEntity create(String username, String passwordHash, String role, Instant createdAt) {
		AppUserJpaEntity user = new AppUserJpaEntity();
		user.id = UUID.randomUUID();
		user.username = username.trim().toLowerCase(java.util.Locale.ROOT);
		user.passwordHash = passwordHash;
		user.role = role;
		user.enabled = true;
		user.createdAt = createdAt;
		return user;
	}
	public UUID getId() { return id; }
	public String getUsername() { return username; }
	public String getPasswordHash() { return passwordHash; }
	public String getRole() { return role; }
	public boolean isEnabled() { return enabled; }
	public Instant getCreatedAt() { return createdAt; }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }
	public void setRole(String role) { this.role = role; }
}
