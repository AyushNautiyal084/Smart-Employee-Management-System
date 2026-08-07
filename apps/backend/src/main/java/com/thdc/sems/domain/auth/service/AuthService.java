package com.thdc.sems.domain.auth.service;

import com.thdc.sems.application.dto.request.LoginRequest;
import com.thdc.sems.application.dto.response.AuthResponse;

/**
 * Service interface for Authentication operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface AuthService {

    /**
     * Authenticates a user and generates JWT tokens.
     *
     * @param request the login request
     * @return the authentication response with tokens
     */
    AuthResponse login(LoginRequest request);

    /**
     * Refreshes an access token using a refresh token.
     *
     * @param refreshToken the refresh token
     * @return the new authentication response
     */
    AuthResponse refreshToken(String refreshToken);

    /**
     * Logs out the current user.
     *
     * @param token the current access token
     */
    void logout(String token);

    /**
     * Logs out the user from all devices.
     *
     * @param username the username
     */
    void logoutAll(String username);
}
