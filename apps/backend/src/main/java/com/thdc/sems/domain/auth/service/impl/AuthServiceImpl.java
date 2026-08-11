package com.thdc.sems.domain.auth.service.impl;

import com.thdc.sems.application.dto.request.LoginRequest;
import com.thdc.sems.application.dto.response.AuthResponse;
import com.thdc.sems.domain.auth.service.AuthService;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import com.thdc.sems.infrastructure.security.jwt.JwtService;
import com.thdc.sems.infrastructure.security.jwt.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementation of AuthService with token rotation, account lockout, and JWT claims.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    @Value("${app.security.max-login-attempts:5}")
    private int maxLoginAttempts;

    @Value("${app.security.account-lock-duration:30}")
    private int accountLockDurationMinutes;

    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for user: {}", request.getUsername());

        // Pre-check: is the account locked?
        User user = userRepository.findByUsername(request.getUsername())
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + request.getUsername()));

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new LockedException("Account is locked until " + user.getLockedUntil());
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            handleFailedLogin(user);
            throw e;
        }

        // Successful login: reset lockout state
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        // Build CustomUserDetails for JWT claims
        CustomUserDetails userDetails = new CustomUserDetails(user);

        List<String> roles = userDetails.getAuthorities().stream()
            .filter(a -> a.getAuthority().startsWith("ROLE_"))
            .map(a -> a.getAuthority().substring(5))
            .toList();
        List<String> permissions = userDetails.getAuthorities().stream()
            .filter(a -> !a.getAuthority().startsWith("ROLE_"))
            .map(a -> a.getAuthority())
            .toList();

        String accessToken = jwtService.generateAccessToken(userDetails, roles, permissions);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        // Store refresh token (multi-device support)
        tokenBlacklistService.storeRefreshToken(
            user.getUsername(), refreshToken, jwtService.getRefreshTokenExpiration()
        );

        // Create server-side session
        tokenBlacklistService.createSession(user.getUsername(), jwtService.getAccessTokenExpiration());

        log.info("User logged in successfully: {}", user.getUsername());

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .expiresIn(jwtService.getAccessTokenExpiration())
            .user(buildUserSummary(user))
            .build();
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        log.info("Token refresh requested");

        if (!jwtService.isTokenValid(refreshToken) || !jwtService.isRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }

        String username = jwtService.extractUsername(refreshToken);

        // Verify the refresh token exists in our store (not revoked)
        if (!tokenBlacklistService.isValidRefreshToken(username, refreshToken)) {
            throw new IllegalArgumentException("Refresh token has been revoked");
        }

        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        // Token rotation: remove old refresh token, issue new pair
        tokenBlacklistService.removeRefreshToken(username, refreshToken);

        CustomUserDetails userDetails = new CustomUserDetails(user);
        List<String> roles = userDetails.getAuthorities().stream()
            .filter(a -> a.getAuthority().startsWith("ROLE_"))
            .map(a -> a.getAuthority().substring(5))
            .toList();
        List<String> permissions = userDetails.getAuthorities().stream()
            .filter(a -> !a.getAuthority().startsWith("ROLE_"))
            .map(a -> a.getAuthority())
            .toList();

        String newAccessToken = jwtService.generateAccessToken(userDetails, roles, permissions);
        String newRefreshToken = jwtService.generateRefreshToken(userDetails);

        // Store the new refresh token
        tokenBlacklistService.storeRefreshToken(
            user.getUsername(), newRefreshToken, jwtService.getRefreshTokenExpiration()
        );

        // Extend session
        tokenBlacklistService.createSession(user.getUsername(), jwtService.getAccessTokenExpiration());

        log.info("Token refreshed successfully for user: {}", username);

        return AuthResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRefreshToken)
            .tokenType("Bearer")
            .expiresIn(jwtService.getAccessTokenExpiration())
            .user(buildUserSummary(user))
            .build();
    }

    @Override
    public void logout(String token) {
        log.info("Logging out user");

        long expirationTime = jwtService.extractExpiration(token).getTime() - System.currentTimeMillis();
        if (expirationTime > 0) {
            tokenBlacklistService.blacklistToken(token, expirationTime);
        }

        // Invalidate session
        String username = jwtService.extractUsername(token);
        if (username != null) {
            tokenBlacklistService.invalidateSession(username);
        }
    }

    @Override
    public void logoutAll(String username) {
        log.info("Logging out user from all devices: {}", username);
        tokenBlacklistService.removeAllRefreshTokens(username);
        tokenBlacklistService.invalidateSession(username);
    }

    private void handleFailedLogin(User user) {
        int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
        user.setFailedLoginAttempts(attempts);

        if (attempts >= maxLoginAttempts) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(accountLockDurationMinutes));
            log.warn("Account locked for user: {} after {} failed attempts", user.getUsername(), attempts);
        }

        userRepository.save(user);
        log.info("Failed login attempt {} for user: {}", attempts, user.getUsername());
    }

    private AuthResponse.UserSummary buildUserSummary(User user) {
        return AuthResponse.UserSummary.builder()
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .employeeId(user.getEmployeeId())
            .roles(user.getRoles().stream().map(com.thdc.sems.domain.user.model.Role::getName).toList())
            .build();
    }
}
