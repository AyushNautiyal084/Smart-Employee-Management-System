package com.thdc.sems.infrastructure.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * JWT Service for token generation, validation, and parsing.
 * Implements secure JWT handling with HMAC-SHA256 (HS256) signing.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.access-token-expiration:900000}")
    private long accessTokenExpiration;

    @Value("${app.jwt.refresh-token-expiration:604800000}")
    private long refreshTokenExpiration;

    @Value("${app.jwt.issuer:sems-backend}")
    private String issuer;

    /**
     * Extracts username from JWT token.
     *
     * @param token the JWT token
     * @return the username
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extracts the token type (access or refresh) from a JWT token.
     */
    public String extractTokenType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    /**
     * Extracts roles from a JWT access token.
     */
    public java.util.List<String> extractRoles(String token) {
        return extractClaim(token, claims -> {
            Object roles = claims.get("roles");
            if (roles instanceof java.util.List<?> list) {
                return list.stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
            }
            return java.util.List.of();
        });
    }

    /**
     * Extracts permissions from a JWT access token.
     */
    public java.util.List<String> extractPermissions(String token) {
        return extractClaim(token, claims -> {
            Object perms = claims.get("permissions");
            if (perms instanceof java.util.List<?> list) {
                return list.stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
            }
            return java.util.List.of();
        });
    }

    /**
     * Checks if the token is a refresh token.
     */
    public boolean isRefreshToken(String token) {
        return "refresh".equals(extractTokenType(token));
    }

    /**
     * Extracts expiration date from JWT token.
     *
     * @param token the JWT token
     * @return the expiration date
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Extracts a specific claim from JWT token.
     *
     * @param token the JWT token
     * @param claimsResolver function to resolve the claim
     * @param <T> the claim type
     * @return the claim value
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Generates an access token for a user with roles and permissions claims.
     *
     * @param userDetails the user details
     * @param roles the user's roles
     * @param permissions the user's permissions
     * @return the JWT access token
     */
    public String generateAccessToken(UserDetails userDetails, java.util.List<String> roles, java.util.List<String> permissions) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access");
        claims.put("roles", roles);
        claims.put("permissions", permissions);
        return generateToken(claims, userDetails, accessTokenExpiration);
    }

    /**
     * Generates an access token for a user (backward-compatible, no claims).
     */
    public String generateAccessToken(UserDetails userDetails) {
        return generateAccessToken(userDetails, java.util.List.of(), java.util.List.of());
    }

    /**
     * Generates a refresh token for a user.
     *
     * @param userDetails the user details
     * @return the JWT refresh token
     */
    public String generateRefreshToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        return generateToken(claims, userDetails, refreshTokenExpiration);
    }

    /**
     * Generates a JWT token with custom claims.
     *
     * @param claims the custom claims
     * @param userDetails the user details
     * @param expiration the expiration time in milliseconds
     * @return the JWT token
     */
    private String generateToken(Map<String, Object> claims, UserDetails userDetails, long expiration) {
        return Jwts.builder()
            .claims(claims)
            .subject(userDetails.getUsername())
            .issuer(issuer)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(getSigningKey())
            .compact();
    }

    /**
     * Validates a JWT token.
     *
     * @param token the JWT token
     * @param userDetails the user details
     * @return true if token is valid
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    /**
     * Validates a JWT token without user details.
     *
     * @param token the JWT token
     * @return true if token is valid
     */
    public boolean isTokenValid(String token) {
        try {
            extractAllClaims(token);
            return !isTokenExpired(token);
        } catch (JwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks if a token is expired.
     *
     * @param token the JWT token
     * @return true if token is expired
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Extracts all claims from JWT token.
     *
     * @param token the JWT token
     * @return the claims
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    /**
     * Gets the signing key for JWT.
     *
     * @return the signing key
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Gets the access token expiration time.
     *
     * @return expiration time in milliseconds
     */
    public long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    /**
     * Gets the refresh token expiration time.
     *
     * @return expiration time in milliseconds
     */
    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }
}
