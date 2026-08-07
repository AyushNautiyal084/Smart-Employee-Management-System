package com.thdc.sems.infrastructure.security.jwt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Service for managing blacklisted JWT tokens.
 * Uses Redis for distributed token blacklist management.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final RedisTemplate<String, String> redisTemplate;
    private static final String BLACKLIST_PREFIX = "blacklisted:token:";
    private static final String USER_REFRESH_SET_PREFIX = "user:refresh_tokens:";
    private static final String USER_SESSION_PREFIX = "user:session:";

    /**
     * Blacklists a JWT token.
     */
    public void blacklistToken(String token, long expirationTime) {
        String key = BLACKLIST_PREFIX + token;
        redisTemplate.opsForValue().set(key, "blacklisted", expirationTime, TimeUnit.MILLISECONDS);
        log.debug("Token blacklisted");
    }

    /**
     * Checks if a token is blacklisted.
     */
    public boolean isTokenBlacklisted(String token) {
        String key = BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    // ---- Refresh token management (multi-refresh per user via Redis SET) ----

    /**
     * Stores a refresh token for a user. Supports multiple concurrent refresh tokens.
     */
    public void storeRefreshToken(String username, String refreshToken, long expirationTime) {
        String key = USER_REFRESH_SET_PREFIX + username;
        redisTemplate.opsForSet().add(key, refreshToken);
        // Set TTL on the set key (refresh token expiration)
        redisTemplate.expire(key, expirationTime, TimeUnit.MILLISECONDS);
        log.debug("Refresh token stored for user: {}", username);
    }

    /**
     * Removes a specific refresh token for a user (token rotation).
     */
    public void removeRefreshToken(String username, String refreshToken) {
        String key = USER_REFRESH_SET_PREFIX + username;
        redisTemplate.opsForSet().remove(key, refreshToken);
        log.debug("Refresh token removed for user: {}", username);
    }

    /**
     * Checks if a refresh token is valid (exists in the user's set).
     */
    public boolean isValidRefreshToken(String username, String refreshToken) {
        String key = USER_REFRESH_SET_PREFIX + username;
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, refreshToken));
    }

    /**
     * Removes all refresh tokens for a user (logout all devices).
     */
    public void removeAllRefreshTokens(String username) {
        String key = USER_REFRESH_SET_PREFIX + username;
        redisTemplate.delete(key);
        log.info("All refresh tokens removed for user: {}", username);
    }

    // ---- Session tracking (server-side session revocation) ----

    /**
     * Creates a session entry for the user (after login).
     */
    public void createSession(String username, long expirationTime) {
        String key = USER_SESSION_PREFIX + username;
        redisTemplate.opsForValue().set(key, "active", expirationTime, TimeUnit.MILLISECONDS);
    }

    /**
     * Checks if the user has an active session.
     */
    public boolean hasActiveSession(String username) {
        String key = USER_SESSION_PREFIX + username;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * Invalidates the user's session (logout / password change).
     */
    public void invalidateSession(String username) {
        String key = USER_SESSION_PREFIX + username;
        redisTemplate.delete(key);
    }
}
