package com.thdc.sems.infrastructure.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TokenBlacklistService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock private RedisTemplate<String, String> redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private SetOperations<String, String> setOperations;

    private TokenBlacklistService service;

    @BeforeEach
    void setUp() {
        service = new TokenBlacklistService(redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
    }

    // ---- blacklist token ----

    @Test
    @DisplayName("Blacklist token stores with expiration")
    void blacklistToken() {
        service.blacklistToken("jwt-123", 300_000L);

        verify(valueOperations).set("blacklisted:token:jwt-123", "blacklisted", 300_000L, TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("Token is blacklisted when key exists")
    void isTokenBlacklisted_true() {
        when(redisTemplate.hasKey("blacklisted:token:jwt-123")).thenReturn(true);

        assertThat(service.isTokenBlacklisted("jwt-123")).isTrue();
    }

    @Test
    @DisplayName("Token is not blacklisted when key absent")
    void isTokenBlacklisted_false() {
        when(redisTemplate.hasKey("blacklisted:token:jwt-123")).thenReturn(false);

        assertThat(service.isTokenBlacklisted("jwt-123")).isFalse();
    }

    // ---- refresh tokens ----

    @Test
    @DisplayName("Store refresh token adds to set and sets TTL")
    void storeRefreshToken() {
        service.storeRefreshToken("user1", "refresh-abc", 604800000L);

        verify(setOperations).add("user:refresh_tokens:user1", "refresh-abc");
        verify(redisTemplate).expire("user:refresh_tokens:user1", 604800000L, TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("Remove refresh token removes from set")
    void removeRefreshToken() {
        service.removeRefreshToken("user1", "refresh-abc");

        verify(setOperations).remove("user:refresh_tokens:user1", "refresh-abc");
    }

    @Test
    @DisplayName("Valid refresh token returns true when member exists")
    void isValidRefreshToken_true() {
        when(setOperations.isMember("user:refresh_tokens:user1", "refresh-abc")).thenReturn(true);

        assertThat(service.isValidRefreshToken("user1", "refresh-abc")).isTrue();
    }

    @Test
    @DisplayName("Invalid refresh token returns false when member absent")
    void isValidRefreshToken_false() {
        when(setOperations.isMember("user:refresh_tokens:user1", "refresh-abc")).thenReturn(false);

        assertThat(service.isValidRefreshToken("user1", "refresh-abc")).isFalse();
    }

    @Test
    @DisplayName("Remove all refresh tokens deletes the entire set")
    void removeAllRefreshTokens() {
        service.removeAllRefreshTokens("user1");

        verify(redisTemplate).delete("user:refresh_tokens:user1");
    }

    // ---- session management ----

    @Test
    @DisplayName("Create session stores active with expiration")
    void createSession() {
        service.createSession("user1", 900_000L);

        verify(valueOperations).set("user:session:user1", "active", 900_000L, TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("Active session detected")
    void hasActiveSession_true() {
        when(redisTemplate.hasKey("user:session:user1")).thenReturn(true);

        assertThat(service.hasActiveSession("user1")).isTrue();
    }

    @Test
    @DisplayName("No active session")
    void hasActiveSession_false() {
        when(redisTemplate.hasKey("user:session:user1")).thenReturn(false);

        assertThat(service.hasActiveSession("user1")).isFalse();
    }

    @Test
    @DisplayName("Invalidate session deletes the key")
    void invalidateSession() {
        service.invalidateSession("user1");

        verify(redisTemplate).delete("user:session:user1");
    }
}
