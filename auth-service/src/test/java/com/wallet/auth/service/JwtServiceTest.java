
package com.wallet.auth.service;

import com.wallet.auth.entity.User;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private final String secret =
            "this-is-a-test-secret-key-at-least-32-characters-long";

    private final long expiration = 60000;

    private User user;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService();

        ReflectionTestUtils.setField(
                jwtService,
                "secretKey",
                secret
        );

        ReflectionTestUtils.setField(
                jwtService,
                "expirationTime",
                expiration
        );

        user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        ReflectionTestUtils.setField(
                user,
                "id",
                42L
        );
    }


    // TEST 1: Successfully generate JWT token
    @Test
    void generateTokenSuccessfully() {

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());

        assertTrue(token.split("\\.").length == 3);
    }


    // TEST 2: Extract username from JWT
    @Test
    void extractUsernameSuccessfully() {

        String token = jwtService.generateToken(user);

        String username =
                jwtService.extractUsername(token);

        assertEquals("drac", username);
    }


    // TEST 3: Verify generated token is valid
    @Test
    void generatedTokenIsValid() {

        String token = jwtService.generateToken(user);

        assertTrue(jwtService.isTokenValid(token));
    }


    // TEST 4: Reject malformed token
    @Test
    void rejectMalformedToken() {

        String token = "invalid.jwt.token";

        assertFalse(jwtService.isTokenValid(token));
    }


    // TEST 5: Reject tampered token
    @Test
    void rejectTamperedToken() {

        String token = jwtService.generateToken(user);

        String tamperedToken = token.substring(0, token.length() - 1)
                + (token.endsWith("a") ? "b" : "a");

        assertFalse(jwtService.isTokenValid(tamperedToken));
    }


    // TEST 6: Reject expired token
    @Test
    void rejectExpiredToken() {

        SecretKey signingKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        Date now = new Date();

        String expiredToken = Jwts.builder()
                .subject("drac")
                .issuedAt(new Date(now.getTime() - 10000))
                .expiration(new Date(now.getTime() - 1000))
                .signWith(signingKey)
                .compact();

        assertFalse(jwtService.isTokenValid(expiredToken));
    }


    // TEST 7: Reject token signed with another secret
    @Test
    void rejectTokenSignedWithDifferentSecret() {

        String token = jwtService.generateToken(user);

        JwtService anotherJwtService = new JwtService();

        ReflectionTestUtils.setField(
                anotherJwtService,
                "secretKey",
                "another-test-secret-key-at-least-32-characters-long"
        );

        ReflectionTestUtils.setField(
                anotherJwtService,
                "expirationTime",
                expiration
        );

        assertFalse(anotherJwtService.isTokenValid(token));
    }


    // TEST 8: Verify token contains correct user claims
    @Test
    void generatedTokenContainsCorrectClaims() {

        String token = jwtService.generateToken(user);

        SecretKey signingKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        var claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("drac", claims.getSubject());
        assertEquals("drac", claims.get("username"));
        assertEquals("USER", claims.get("role"));
        assertEquals(42, ((Number) claims.get("userId")).longValue());

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

}
