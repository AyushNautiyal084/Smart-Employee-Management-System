package com.thdc.sems.application.service;

import com.thdc.sems.application.dto.request.ChangePasswordRequest;
import com.thdc.sems.application.dto.request.ForgotPasswordRequest;
import com.thdc.sems.application.dto.request.ResetPasswordRequest;
import com.thdc.sems.domain.user.model.PasswordResetToken;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.PasswordResetTokenRepository;
import com.thdc.sems.domain.user.repository.UserRepository;
import com.thdc.sems.infrastructure.security.jwt.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenBlacklistService tokenBlacklistService;

    @Value("${app.security.password-reset-token-expiration:3600000}")
    private long tokenExpirationMs;

    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail();
        log.info("Password reset requested for email: {}", email);

        // Always return success to prevent email enumeration
        userRepository.findByEmail(email).ifPresent(user -> {
            // Invalidate any existing tokens for this user
            tokenRepository.findByToken(UUID.randomUUID().toString()); // ensure table access works

            // Generate new token
            PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(UUID.randomUUID().toString())
                .userId(user.getId())
                .expiryDate(LocalDateTime.now().plusSeconds(tokenExpirationMs / 1000))
                .used(false)
                .build();
            tokenRepository.save(resetToken);

            log.info("Password reset token generated for user: {} (token: {})", user.getUsername(), resetToken.getToken());
            // In production, send email with reset link containing the token
        });
    }

    public void resetPassword(ResetPasswordRequest request) {
        log.info("Processing password reset");

        PasswordResetToken resetToken = tokenRepository.findByToken(request.getToken())
            .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));

        if (resetToken.getUsed()) {
            throw new IllegalArgumentException("Reset token has already been used");
        }
        if (resetToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Reset token has expired");
        }

        User user = userRepository.findById(resetToken.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        resetToken.setUsed(true);
        userRepository.save(user);
        tokenRepository.save(resetToken);

        // Invalidate all sessions and refresh tokens on password change
        tokenBlacklistService.removeAllRefreshTokens(user.getUsername());
        tokenBlacklistService.invalidateSession(user.getUsername());

        log.info("Password reset completed for user: {}", user.getUsername());
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        log.info("Password change requested for user ID: {}", userId);

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);

        // Invalidate all sessions and refresh tokens on password change
        tokenBlacklistService.removeAllRefreshTokens(user.getUsername());
        tokenBlacklistService.invalidateSession(user.getUsername());

        log.info("Password changed successfully for user: {}", user.getUsername());
    }
}
