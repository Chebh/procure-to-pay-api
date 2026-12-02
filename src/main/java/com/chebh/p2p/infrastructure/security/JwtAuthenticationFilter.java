package com.chebh.p2p.infrastructure.security;

import com.chebh.p2p.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final Set<String> ALLOWED_ROLES = Set.of(
			"REQUESTER", "APPROVER", "MANAGER", "BUYER", "FINANCE", "ADMIN", "AUDITOR");

	private final SecretKey signingKey;
	private final JwtProperties properties;
	private final AuthenticationEntryPoint authenticationEntryPoint;

	public JwtAuthenticationFilter(
			SecretKey signingKey,
			JwtProperties properties,
			AuthenticationEntryPoint authenticationEntryPoint) {
		this.signingKey = signingKey;
		this.properties = properties;
		this.authenticationEntryPoint = authenticationEntryPoint;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String authorization = request.getHeader("Authorization");
		if (authorization == null || !authorization.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}

		try {
			String token = authorization.substring("Bearer ".length()).trim();
			Claims claims = Jwts.parser()
					.verifyWith(signingKey)
					.requireIssuer(properties.getIssuer())
					.requireAudience(properties.getAudience())
					.build()
					.parseSignedClaims(token)
					.getPayload();
			String subject = claims.getSubject();
			if (subject == null || subject.isBlank() || subject.length() > 255
					|| claims.getExpiration() == null) {
				throw new JwtException("JWT must include a valid subject and expiration");
			}
			List<SimpleGrantedAuthority> authorities = authoritiesFrom(claims);
			UsernamePasswordAuthenticationToken authentication =
					UsernamePasswordAuthenticationToken.authenticated(
							subject, null, authorities);
			SecurityContextHolder.getContext().setAuthentication(authentication);
		} catch (JwtException | IllegalArgumentException exception) {
			SecurityContextHolder.clearContext();
			authenticationEntryPoint.commence(request, response,
					new BadCredentialsException("Invalid bearer token", exception));
			return;
		}
		filterChain.doFilter(request, response);
	}

	private static List<SimpleGrantedAuthority> authoritiesFrom(Claims claims) {
		Object rawRoles = claims.get("roles");
		if (!(rawRoles instanceof Collection<?> roles) || roles.isEmpty()) {
			throw new JwtException("JWT must include at least one role");
		}
		return roles.stream()
				.map(role -> {
					if (!(role instanceof String value) || !ALLOWED_ROLES.contains(value)) {
						throw new JwtException("JWT contains an unsupported role");
					}
					return new SimpleGrantedAuthority("ROLE_" + value);
				})
				.toList();
	}
}
