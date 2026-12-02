package com.chebh.p2p.application.auth;

import com.chebh.p2p.config.JwtProperties;
import com.chebh.p2p.domain.common.DomainException;
import com.chebh.p2p.infrastructure.persistence.AppUserJpaEntity;
import com.chebh.p2p.infrastructure.persistence.AppUserRepository;
import com.chebh.p2p.infrastructure.persistence.AppSettingsJpaEntity;
import com.chebh.p2p.infrastructure.persistence.AppSettingsRepository;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class AuthService {
	private static final long TOKEN_LIFETIME_SECONDS = 8 * 60 * 60;
	private final AppUserRepository users;
	private final AppSettingsRepository settings;
	private final PasswordEncoder passwords;
	private final SecretKey signingKey;
	private final JwtProperties jwtProperties;
	private final Clock clock;
	private final String bootstrapToken;

	public AuthService(AppUserRepository users, AppSettingsRepository settings,
			PasswordEncoder passwords, SecretKey signingKey,
			JwtProperties jwtProperties, Clock clock,
			@Value("${app.security.bootstrap-token:}") String bootstrapToken) {
		this.users = users;
		this.settings = settings;
		this.passwords = passwords;
		this.signingKey = signingKey;
		this.jwtProperties = jwtProperties;
		this.clock = clock;
		this.bootstrapToken = bootstrapToken;
	}

	@Transactional
	public AppUserJpaEntity registerRequester(String username, String password) {
		return createUser(username, password, "REQUESTER");
	}

	@Transactional
	public AppUserJpaEntity bootstrapAdmin(String suppliedToken, String username, String password) {
		if (bootstrapToken.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Admin bootstrap is not configured");
		}
		if (!MessageDigest.isEqual(bootstrapToken.getBytes(StandardCharsets.UTF_8),
				suppliedToken.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid bootstrap token");
		}
		AppSettingsJpaEntity appSettings = settings.lockById(1);
		if (appSettings.isBootstrapCompleted()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An administrator has already been created");
		}
		AppUserJpaEntity admin = createUser(username, password, "ADMIN");
		appSettings.completeBootstrap();
		settings.saveAndFlush(appSettings);
		return admin;
	}

	@Transactional
	public AppUserJpaEntity createManagedUser(String username, String password, String role) {
		return createUser(username, password, role);
	}

	@Transactional(readOnly = true)
	public List<AppUserJpaEntity> listUsers() {
		return users.findAllByOrderByUsernameAsc();
	}

	@Transactional(readOnly = true)
	public Token issueToken(String username, String password) {
		AppUserJpaEntity user = users.findByUsernameIgnoreCase(username.trim())
				.filter(AppUserJpaEntity::isEnabled)
				.filter(candidate -> passwords.matches(password, candidate.getPasswordHash()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
		Instant now = clock.instant();
		Instant expiresAt = now.plusSeconds(TOKEN_LIFETIME_SECONDS);
		String token = Jwts.builder()
				.issuer(jwtProperties.getIssuer())
				.audience().add(jwtProperties.getAudience()).and()
				.subject(user.getUsername())
				.claim("roles", List.of(user.getRole()))
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiresAt))
				.signWith(signingKey)
				.compact();
		return new Token(token, expiresAt, user.getUsername(), List.of(user.getRole()));
	}

	private AppUserJpaEntity createUser(String username, String password, String role) {
		String normalizedUsername = username.trim();
		if (normalizedUsername.isBlank()) {
			throw new DomainException("Username is required");
		}
		if (users.existsByUsernameIgnoreCase(normalizedUsername)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already registered");
		}
		return users.saveAndFlush(AppUserJpaEntity.create(normalizedUsername,
				passwords.encode(password), role, clock.instant()));
	}

	public record Token(String accessToken, Instant expiresAt, String username, List<String> roles) {}
}
