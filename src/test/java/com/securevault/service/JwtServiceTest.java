package com.securevault.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "expirationMs", 60_000L);
    }

    @Test
    void generateToken_returnsNonEmptyJwt() {
        String token = jwtService.generateToken("user@example.com", "USER");

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void generateToken_extractEmailReturnsSubject() {
        String token = jwtService.generateToken("user@example.com", "USER");

        assertEquals("user@example.com", jwtService.extractEmail(token));
    }

    @Test
    void generateToken_extractRoleReturnsRoleClaim() {
        String token = jwtService.generateToken("user@example.com", "ADMIN");

        assertEquals("ADMIN", jwtService.extractRole(token));
    }

    @Test
    void isTokenValid_returnsTrueForMatchingUser() {
        String token = jwtService.generateToken("user@example.com", "USER");

        assertTrue(jwtService.isTokenValid(token, "user@example.com"));
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUser() {
        String token = jwtService.generateToken("user@example.com", "USER");

        assertFalse(jwtService.isTokenValid(token, "other@example.com"));
    }

    @Test
    void expiredToken_isRejected() {
        SecretKey signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(TEST_SECRET));
        Date now = new Date();
        Date issuedAt = new Date(now.getTime() - 120_000L);
        Date expiration = new Date(now.getTime() - 60_000L);

        String expiredToken = Jwts.builder()
                .subject("user@example.com")
                .claim("role", "USER")
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();

        assertThrows(ExpiredJwtException.class,
                () -> jwtService.isTokenValid(expiredToken, "user@example.com"));
    }

    @Test
    void malformedToken_isRejected() {
        assertThrows(JwtException.class,
                () -> jwtService.extractEmail("not.a.jwt"));
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtService.generateToken("user@example.com", "USER");
        String[] parts = token.split("\\.");
        char replacement = parts[2].charAt(0) == 'A' ? 'B' : 'A';
        parts[2] = replacement + parts[2].substring(1);
        String tamperedToken = String.join(".", parts);

        assertThrows(JwtException.class,
                () -> jwtService.extractEmail(tamperedToken));
    }

    @Test
    void tokenSignedWithDifferentKey_isRejected() {
        String differentSecret = Base64.getEncoder().encodeToString(
                "abcdef0123456789abcdef0123456789".getBytes(StandardCharsets.UTF_8));
        SecretKey differentKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(differentSecret));

        String token = Jwts.builder()
                .subject("user@example.com")
                .claim("role", "USER")
                .expiration(new Date(System.currentTimeMillis() + 60_000L))
                .signWith(differentKey)
                .compact();

        assertThrows(JwtException.class,
                () -> jwtService.extractEmail(token));
    }

    @Test
    void validSigningKey_allowsTokenGeneration() {
        assertNotNull(jwtService.generateToken("user@example.com", "USER"));
    }

    @Test
    void weakSigningKey_isRejected() {
        String weakSecret = Base64.getEncoder().encodeToString(
                "0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        ReflectionTestUtils.setField(jwtService, "secret", weakSecret);

        assertThrows(WeakKeyException.class,
                () -> jwtService.generateToken("user@example.com", "USER"));
    }

    @Test
    void invalidBase64SigningKey_isRejected() {
        ReflectionTestUtils.setField(jwtService, "secret", "%%%not-base64%%%");

        assertThrows(DecodingException.class,
                () -> jwtService.generateToken("user@example.com", "USER"));
    }

    @Test
    void generatedToken_hasIssuedAtAndExpirationMetadata() {
        ReflectionTestUtils.setField(jwtService, "expirationMs", 60_000L);
        long beforeGeneration = System.currentTimeMillis();
        String token = jwtService.generateToken("user@example.com", "USER");
        long afterGeneration = System.currentTimeMillis();

        SecretKey signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(TEST_SECRET));
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Date issuedAt = claims.getIssuedAt();
        Date expiration = claims.getExpiration();

        assertNotNull(issuedAt,
                "issuedAt missing; actual claims: " + claims);
        assertNotNull(expiration,
                "expiration missing; actual claims: " + claims);

        // JJWT serializes NumericDate claims to whole-second precision.
        // Allow one second of truncation when comparing issuedAt to wall-clock time.
        assertTrue(issuedAt.getTime() >= beforeGeneration - 1_000,
                "issuedAt was outside generation window: issuedAt=" + issuedAt
                        + ", beforeGeneration=" + new Date(beforeGeneration)
                        + ", afterGeneration=" + new Date(afterGeneration));
        assertTrue(issuedAt.getTime() <= afterGeneration,
                "issuedAt was outside generation window: issuedAt=" + issuedAt
                        + ", beforeGeneration=" + new Date(beforeGeneration)
                        + ", afterGeneration=" + new Date(afterGeneration));

        assertTrue(expiration.after(issuedAt),
                "expiration must be after issuedAt: issuedAt=" + issuedAt
                        + ", expiration=" + expiration);

        long durationMs = expiration.getTime() - issuedAt.getTime();
        assertTrue(durationMs >= 59_000 && durationMs <= 61_000,
                "unexpected expiration duration: issuedAt=" + issuedAt
                        + ", expiration=" + expiration
                        + ", durationMs=" + durationMs);
    }
}
