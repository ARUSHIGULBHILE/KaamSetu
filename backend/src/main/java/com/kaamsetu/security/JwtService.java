package com.kaamsetu.security;

import com.kaamsetu.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

// Generates and validates HS256 JWT tokens carrying user id and role.
@Service
public class JwtService {

    private static final String ROLE_CLAIM = "role";
    private static final int MIN_SECRET_BYTES = 32;

    private final String secret;
    private final long expirationDays;
    private SecretKey signingKey;

    public JwtService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-days:7}") long expirationDays) {
        this.secret = secret;
        this.expirationDays = expirationDays;
    }

    // Refuse to start the app with a missing, blank, or weak (< 32 bytes) JWT secret.
    @PostConstruct
    public void init() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.jwt.secret must be set and not blank");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 UTF-8 bytes");
        }
        if (expirationDays <= 0) {
            throw new IllegalStateException("app.jwt.expiration-days must be greater than 0");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, Role role) {
        Instant now = Instant.now();
        Instant expiry = now.plus(Duration.ofDays(expirationDays));
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public AuthPrincipal parseAndValidate(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String subject = claims.getSubject();
        String roleName = claims.get(ROLE_CLAIM, String.class);
        if (subject == null || roleName == null) {
            throw new IllegalArgumentException("JWT is missing required claims");
        }
        return new AuthPrincipal(Long.valueOf(subject), Role.valueOf(roleName));
    }

    public Long extractUserId(String token) {
        return parseAndValidate(token).id();
    }

    public Role extractRole(String token) {
        return parseAndValidate(token).role();
    }
}
