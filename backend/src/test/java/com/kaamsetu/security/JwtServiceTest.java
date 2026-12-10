package com.kaamsetu.security;

import com.kaamsetu.user.Role;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Unit tests for JwtService token creation, validation, and startup secret checks.
class JwtServiceTest {

    private static final String VALID_SECRET = "kaamsetu-unit-test-secret-key-at-least-32-bytes";

    @Test
    void refusesMissingOrShortSecretOnStartup() {
        JwtService blankService = new JwtService("   ", 7);
        assertThatThrownBy(blankService::init)
                .isInstanceOf(IllegalStateException.class);

        JwtService shortService = new JwtService("short-secret-under-32-bytes", 7);
        assertThatThrownBy(shortService::init)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void generatesAndValidatesTokenClaims() {
        JwtService jwtService = new JwtService(VALID_SECRET, 7);
        jwtService.init();

        String token = jwtService.generateToken(42L, Role.WORKER);
        AuthPrincipal principal = jwtService.parseAndValidate(token);

        assertThat(principal.id()).isEqualTo(42L);
        assertThat(principal.role()).isEqualTo(Role.WORKER);
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.extractRole(token)).isEqualTo(Role.WORKER);
    }

    @Test
    void rejectsForgedAndExpiredTokens() {
        JwtService jwtService = new JwtService(VALID_SECRET, 7);
        jwtService.init();

        JwtService otherKeyService = new JwtService("different-unit-test-secret-at-least-32-bytes", 7);
        otherKeyService.init();
        String forged = otherKeyService.generateToken(1L, Role.ADMIN);

        assertThatThrownBy(() -> jwtService.parseAndValidate(forged))
                .isInstanceOf(JwtException.class);

        String expired = Jwts.builder()
                .subject("1")
                .claim("role", "WORKER")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(VALID_SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertThatThrownBy(() -> jwtService.parseAndValidate(expired))
                .isInstanceOf(JwtException.class);
    }
}
