package com.thdc.sems.domain.auth.service.impl;

import com.thdc.sems.application.dto.request.LoginRequest;
import com.thdc.sems.application.dto.response.AuthResponse;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import com.thdc.sems.infrastructure.security.jwt.JwtService;
import com.thdc.sems.infrastructure.security.jwt.TokenBlacklistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserRepository userRepository;
    @Mock private JwtService jwtService;
    @Mock private TokenBlacklistService tokenBlacklistService;

    @InjectMocks private AuthServiceImpl authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "maxLoginAttempts", 5);
        ReflectionTestUtils.setField(authService, "accountLockDurationMinutes", 30);

        Role role = Role.builder().id(1L).name("EMPLOYEE").permissions(new HashSet<>()).build();
        Set<Role> roles = new HashSet<>();
        roles.add(role);

        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .password("encoded-password")
                .email("test@thdc.co.in")
                .employeeId(10L)
                .roles(roles)
                .failedLoginAttempts(0)
                .lockedUntil(null)
                .enabled(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .build();

        lenient().when(jwtService.getAccessTokenExpiration()).thenReturn(900000L);
        lenient().when(jwtService.getRefreshTokenExpiration()).thenReturn(604800000L);
    }

    // ---- login ----

    @Test
    @DisplayName("Login success — resets lockout, returns tokens")
    void login_success() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(mock(Authentication.class));
        when(jwtService.generateAccessToken(any(UserDetails.class), anyList(), anyList()))
                .thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(UserDetails.class)))
                .thenReturn("refresh-token");

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");

        // lockout state reset
        assertThat(testUser.getFailedLoginAttempts()).isZero();
        assertThat(testUser.getLockedUntil()).isNull();
        assertThat(testUser.getLastLoginAt()).isNotNull();

        verify(userRepository).save(testUser);
        verify(tokenBlacklistService).storeRefreshToken("testuser", "refresh-token", 604800000L);
        verify(tokenBlacklistService).createSession("testuser", 900000L);
    }

    @Test
    @DisplayName("Login — user not found throws UsernameNotFoundException")
    void login_userNotFound() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest();
        request.setUsername("unknown");
        request.setPassword("password123");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(org.springframework.security.core.userdetails.UsernameNotFoundException.class);

        verifyNoInteractions(authenticationManager);
    }

    @Test
    @DisplayName("Login — locked account throws LockedException without authenticating")
    void login_lockedAccount() {
        testUser.setLockedUntil(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(org.springframework.security.authentication.LockedException.class);

        verifyNoInteractions(authenticationManager);
    }

    @Test
    @DisplayName("Login — bad credentials increments failed attempts")
    void login_badCredentials_incrementsAttempts() {
        testUser.setFailedLoginAttempts(2);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrong");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(testUser.getFailedLoginAttempts()).isEqualTo(3);
        assertThat(testUser.getLockedUntil()).isNull();
        verify(userRepository).save(testUser);
    }

    @Test
    @DisplayName("Login —5th failed attempt locks the account")
    void login_fifthFailedAttempt_locksAccount() {
        testUser.setFailedLoginAttempts(4);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrong");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(testUser.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(testUser.getLockedUntil()).isNotNull();
        assertThat(testUser.getLockedUntil()).isAfter(LocalDateTime.now());
        verify(userRepository).save(testUser);
    }

    // ---- refreshToken ----

    @Test
    @DisplayName("Refresh token — valid token rotates and returns new pair")
    void refreshToken_validRotation() {
        when(jwtService.isTokenValid("old-refresh")).thenReturn(true);
        when(jwtService.isRefreshToken("old-refresh")).thenReturn(true);
        when(jwtService.extractUsername("old-refresh")).thenReturn("testuser");
        when(tokenBlacklistService.isValidRefreshToken("testuser", "old-refresh")).thenReturn(true);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(jwtService.generateAccessToken(any(UserDetails.class), anyList(), anyList()))
                .thenReturn("new-access");
        when(jwtService.generateRefreshToken(any(UserDetails.class)))
                .thenReturn("new-refresh");

        AuthResponse response = authService.refreshToken("old-refresh");

        assertThat(response.getAccessToken()).isEqualTo("new-access");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh");

        verify(tokenBlacklistService).removeRefreshToken("testuser", "old-refresh");
        verify(tokenBlacklistService).storeRefreshToken("testuser", "new-refresh", 604800000L);
        verify(tokenBlacklistService).createSession("testuser", 900000L);
    }

    @Test
    @DisplayName("Refresh token — invalid token throws")
    void refreshToken_invalidToken() {
        when(jwtService.isTokenValid("bad")).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshToken("bad"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid or expired");
    }

    @Test
    @DisplayName("Refresh token — revoked token throws")
    void refreshToken_revokedToken() {
        when(jwtService.isTokenValid("revoked")).thenReturn(true);
        when(jwtService.isRefreshToken("revoked")).thenReturn(true);
        when(jwtService.extractUsername("revoked")).thenReturn("testuser");
        when(tokenBlacklistService.isValidRefreshToken("testuser", "revoked")).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshToken("revoked"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("revoked");
    }

    // ---- logout ----

    @Test
    @DisplayName("Logout — blacklists token and invalidates session")
    void logout() {
        when(jwtService.extractExpiration("access-token"))
                .thenReturn(new Date(System.currentTimeMillis() + 3600_000));
        when(jwtService.extractUsername("access-token")).thenReturn("testuser");

        authService.logout("access-token");

        verify(tokenBlacklistService).blacklistToken(eq("access-token"), anyLong());
        verify(tokenBlacklistService).invalidateSession("testuser");
    }

    @Test
    @DisplayName("Logout — expired token skips blacklist but still invalidates session")
    void logout_expiredToken() {
        when(jwtService.extractExpiration("expired-token"))
                .thenReturn(new Date(System.currentTimeMillis() - 1000));
        when(jwtService.extractUsername("expired-token")).thenReturn("testuser");

        authService.logout("expired-token");

        verify(tokenBlacklistService, never()).blacklistToken(anyString(), anyLong());
        verify(tokenBlacklistService).invalidateSession("testuser");
    }

    @Test
    @DisplayName("Logout all — removes all refresh tokens and session")
    void logoutAll() {
        authService.logoutAll("testuser");

        verify(tokenBlacklistService).removeAllRefreshTokens("testuser");
        verify(tokenBlacklistService).invalidateSession("testuser");
    }
}
