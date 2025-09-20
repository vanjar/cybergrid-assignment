package com.cybergrid.assignment.api.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtTokenUtilTest {

    @Spy
    @InjectMocks
    private JwtTokenUtil jwtTokenUtil;

    private UserDetails userDetails;
    private String testSecret;
    private long testExpiration;

    @BeforeEach
    void setUp() {
        // Create a test user
        userDetails = new User("testuser", "password", new ArrayList<>());

        // Set up test secret and expiration
        testSecret = Base64.getEncoder().encodeToString("testSecretKeyWithAtLeast32Characters!!".getBytes());
        testExpiration = 3600000; // 1 hour in milliseconds

        // Inject values using ReflectionTestUtils
        ReflectionTestUtils.setField(jwtTokenUtil, "secret", testSecret);
        ReflectionTestUtils.setField(jwtTokenUtil, "jwtExpiration", testExpiration);
    }

    @Nested
    @DisplayName("Token Generation Tests")
    class TokenGenerationTests {

        @Test
        @DisplayName("Should generate token with correct username")
        void shouldGenerateTokenWithCorrectUsername() {
            // When
            String token = jwtTokenUtil.generateToken(userDetails);

            // Then
            assertNotNull(token);
            assertEquals("testuser", jwtTokenUtil.extractUsername(token));
        }

        @Test
        @DisplayName("Should generate token with proper expiration")
        void shouldGenerateTokenWithProperExpiration() {
            // Given
            long currentTimeMillis = System.currentTimeMillis();

            // When
            String token = jwtTokenUtil.generateToken(userDetails);
            Date expiration = jwtTokenUtil.extractExpiration(token);

            // Then
            assertNotNull(expiration);
            long diff = expiration.getTime() - currentTimeMillis;

            // Should be roughly the expiration time (allow 1 second tolerance)
            assertTrue(diff <= testExpiration && diff > testExpiration - 1000);
        }
    }

    @Nested
    @DisplayName("Token Validation Tests")
    class TokenValidationTests {

        @Test
        @DisplayName("Should validate token with correct user")
        void shouldValidateTokenWithCorrectUser() {
            // Given
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            boolean isValid = jwtTokenUtil.validateToken(token, userDetails);

            // Then
            assertTrue(isValid);
        }

        @Test
        @DisplayName("Should not validate token with incorrect user")
        void shouldNotValidateTokenWithIncorrectUser() {
            // Given
            String token = jwtTokenUtil.generateToken(userDetails);
            UserDetails differentUser = new User("differentuser", "password", new ArrayList<>());

            // When
            boolean isValid = jwtTokenUtil.validateToken(token, differentUser);

            // Then
            assertFalse(isValid);
        }

        @Test
        @DisplayName("Should not validate expired token")
        void shouldNotValidateExpiredToken() {
            // Given
            // Set a very short expiration time
            ReflectionTestUtils.setField(jwtTokenUtil, "jwtExpiration", 0L);
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            boolean isValid = jwtTokenUtil.validateToken(token, userDetails);

            // Then
            assertFalse(isValid);
        }
    }

    @Nested
    @DisplayName("Token Claim Extraction Tests")
    class TokenClaimExtractionTests {

        @Test
        @DisplayName("Should extract username from token")
        void shouldExtractUsernameFromToken() {
            // Given
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            String username = jwtTokenUtil.extractUsername(token);

            // Then
            assertEquals("testuser", username);
        }

        @Test
        @DisplayName("Should extract expiration date from token")
        void shouldExtractExpirationDateFromToken() {
            // Given
            long currentTimeMillis = System.currentTimeMillis();
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            Date expiration = jwtTokenUtil.extractExpiration(token);

            // Then
            assertNotNull(expiration);
            assertTrue(expiration.after(new Date(currentTimeMillis)));
            assertTrue(expiration.before(new Date(currentTimeMillis + testExpiration + 1000)));
        }

    }

    @Nested
    @DisplayName("Token Expiration Tests")
    class TokenExpirationTests {

        @Test
        @DisplayName("Should correctly identify unexpired token")
        void shouldCorrectlyIdentifyUnexpiredToken() {
            // Given
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            boolean isExpired = jwtTokenUtil.isTokenExpired(token);

            // Then
            assertFalse(isExpired);
        }

        @Test
        @DisplayName("Should correctly identify expired token")
        void shouldCorrectlyIdentifyExpiredToken() {
            // Given
            // Create a token that expires immediately
            ReflectionTestUtils.setField(jwtTokenUtil, "jwtExpiration", -100000L);
            String token = jwtTokenUtil.generateToken(userDetails);

            // When
            boolean isExpired = jwtTokenUtil.isTokenExpired(token);

            // Then
            assertTrue(isExpired);
        }
    }
}