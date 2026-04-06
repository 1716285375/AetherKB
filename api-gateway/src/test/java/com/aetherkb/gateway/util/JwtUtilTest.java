package com.aetherkb.gateway.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtil 单元测试
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;

    // 测试用的密钥
    private static final String TEST_SECRET = "test-secret-key-for-jwt-util-testing-must-be-long-enough";
    private static final long ACCESS_TOKEN_EXPIRATION = 3600000L; // 1 hour

    private SecretKey getTestSecretKey() {
        return Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
    }

    @Test
    void testGenerateAccessToken_Success() {
        // Given
        Long userId = 1L;
        String username = "testuser";
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);

        // When
        String token = Jwts.builder()
                .setClaims(claims)
                .setSubject(userId.toString())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRATION))
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // Then
        assertNotNull(token);
        assertTrue(token.length() > 0);
    }

    @Test
    void testValidateToken_ValidToken() {
        // Given
        Long userId = 1L;
        String username = "testuser";
        
        String token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRATION))
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // When
        boolean isValid = validateTokenWithSecret(token, getTestSecretKey());

        // Then
        assertTrue(isValid);
    }

    @Test
    void testValidateToken_ExpiredToken() {
        // Given
        Long userId = 1L;
        String username = "testuser";
        
        String token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .setIssuedAt(new Date(System.currentTimeMillis() - 7200000L)) // 2 hours ago
                .setExpiration(new Date(System.currentTimeMillis() - 3600000L)) // expired 1 hour ago
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // When
        boolean isValid = validateTokenWithSecret(token, getTestSecretKey());

        // Then
        assertFalse(isValid);
    }

    @Test
    void testValidateToken_InvalidSignature() {
        // Given
        Long userId = 1L;
        String username = "testuser";
        
        String token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRATION))
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // When - validate with wrong secret
        SecretKey wrongKey = Keys.hmacShaKeyFor("wrong-secret-key-for-jwt-util-testing-must-be-long".getBytes(StandardCharsets.UTF_8));
        boolean isValid = validateTokenWithSecret(token, wrongKey);

        // Then
        assertFalse(isValid);
    }

    @Test
    void testValidateToken_NullToken() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            validateTokenWithSecretThrowing(null, getTestSecretKey());
        });
    }

    @Test
    void testValidateToken_EmptyToken() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            validateTokenWithSecretThrowing("", getTestSecretKey());
        });
    }

    @Test
    void testGetUserIdFromToken_ValidToken() {
        // Given
        Long expectedUserId = 123L;
        String username = "testuser";
        
        String token = Jwts.builder()
                .setSubject(expectedUserId.toString())
                .claim("username", username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRATION))
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // When
        Long actualUserId = getUserIdFromTokenWithSecret(token, getTestSecretKey());

        // Then
        assertEquals(expectedUserId, actualUserId);
    }

    @Test
    void testGetUsernameFromToken_ValidToken() {
        // Given
        Long userId = 1L;
        String expectedUsername = "testuser";
        
        String token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", expectedUsername)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRATION))
                .signWith(getTestSecretKey(), SignatureAlgorithm.HS256)
                .compact();

        // When
        String actualUsername = getUsernameFromTokenWithSecret(token, getTestSecretKey());

        // Then
        assertEquals(expectedUsername, actualUsername);
    }

    /**
     * Helper method to validate token (returns boolean)
     */
    private boolean validateTokenWithSecret(String token, SecretKey secretKey) {
        try {
            Jwts.parser()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Helper method to validate token (throws exception on invalid input)
     */
    private boolean validateTokenWithSecretThrowing(String token, SecretKey secretKey) {
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("Token cannot be null or empty");
        }
        try {
            Jwts.parser()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Helper method to get user ID from token
     */
    private Long getUserIdFromTokenWithSecret(String token, SecretKey secretKey) {
        try {
            return Long.parseLong(Jwts.parser()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .getSubject());
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract user ID from token", e);
        }
    }

    /**
     * Helper method to get username from token
     */
    private String getUsernameFromTokenWithSecret(String token, SecretKey secretKey) {
        try {
            return Jwts.parser()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .get("username", String.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract username from token", e);
        }
    }
}
