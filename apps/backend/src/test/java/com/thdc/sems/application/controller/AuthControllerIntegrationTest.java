package com.thdc.sems.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thdc.sems.application.dto.request.LoginRequest;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.RoleRepository;
import com.thdc.sems.domain.user.repository.UserRepository;
import com.thdc.sems.infrastructure.config.TestContainersConfig;
import com.thdc.sems.infrastructure.config.TestJacksonConfig;
import com.thdc.sems.infrastructure.security.jwt.JwtService;
import com.thdc.sems.infrastructure.security.jwt.TokenBlacklistService;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.not;

/**
 * Integration tests for AuthController — validates the full login / refresh /
 * logout flow against a real PostgreSQL database and Redis session store.
 *
 * <p>Covers: 401 on bad credentials, 400 on malformed/missing body, 200 on
 * successful login returning valid JWT tokens, token refresh round-trip,
 * and logout behaviour.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestContainersConfig.class, TestJacksonConfig.class})
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwtService;
    @Autowired private TokenBlacklistService tokenBlacklistService;

private Role adminRole;

    @BeforeEach
    void setUp() {
        // ADMIN role may not be seeded in test database (Flyway disabled) - create if not exists
        adminRole = roleRepository.findByName("ADMIN").orElseGet(() ->
                roleRepository.save(Role.builder().name("ADMIN").description("Administrative control across all modules").active(true).build()));
    }

    // ---- helpers ----

    private User seedUser(String username, String encodedPassword, Role... roles) {
        Set<Role> roleSet = new HashSet<>(Set.of(roles));
        User user = User.builder()
                .username(username)
                .password(encodedPassword)
                .email(username + "@test.com")
                .employeeId(null)
                .roles(roleSet)
                .enabled(true)
                .build();
        return userRepository.save(user);
    }

    // ---- login ----

    @Test
    @DisplayName("POST /auth/login — unknown user returns 401")
    void login_unknownUser_returns401() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("ghost");
        req.setPassword("password");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("AUTHENTICATION_FAILED"));
    }

    @Test
    @DisplayName("POST /auth/login — bad credentials returns 401 with INVALID_CREDENTIALS")
    void login_badCredentials_returns401() throws Exception {
        seedUser("realuser", passwordEncoder.encode("correct-password"), adminRole);

        LoginRequest req = new LoginRequest();
        req.setUsername("realuser");
        req.setPassword("wrong-password");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("POST /auth/login — empty body returns 400 (validation)")
    void login_emptyBody_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /auth/login — valid credentials returns JWT tokens")
    void login_success_returnsTokens() throws Exception {
        seedUser("admin.user", passwordEncoder.encode("secret123"), adminRole);

        LoginRequest req = new LoginRequest();
        req.setUsername("admin.user");
        req.setPassword("secret123");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    // ---- refresh ----

    @Test
    @DisplayName("POST /auth/refresh — valid refresh token returns new token pair")
    void refreshToken_valid_returnsNewTokens() throws Exception {
        User user = seedUser("refreshuser", passwordEncoder.encode("pass"), adminRole);
        CustomUserDetails details = new CustomUserDetails(user);

        String refresh = jwtService.generateRefreshToken(details);
        tokenBlacklistService.storeRefreshToken("refreshuser", refresh, 604800000L);
        tokenBlacklistService.createSession("refreshuser", 900000L);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .param("refreshToken", refresh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken", not(refresh)));
    }

    @Test
    @DisplayName("POST /auth/refresh — invalid token returns 400")
    void refreshToken_invalid_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .param("refreshToken", "totally.bogus.token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_ARGUMENT"));
    }

    @Test
    @DisplayName("POST /auth/refresh — revoked token returns 400")
    void refreshToken_revoked_returns400() throws Exception {
        User user = seedUser("revoked.user", passwordEncoder.encode("pass"), adminRole);
        CustomUserDetails details = new CustomUserDetails(user);

        String refresh = jwtService.generateRefreshToken(details);
        // Intentionally NOT storing the token → isValidRefreshToken returns false

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .param("refreshToken", refresh))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_ARGUMENT"));
    }

    // ---- logout ----

    @Test
    @DisplayName("POST /auth/logout — no Authorization header returns 400")
    void logout_noHeader_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_ARGUMENT"));
    }

    @Test
    @DisplayName("POST /auth/logout — valid token blacklists it and ends session")
    void logout_validToken_returns200() throws Exception {
        User user = seedUser("logout.user", passwordEncoder.encode("pass"), adminRole);
        CustomUserDetails details = new CustomUserDetails(user);

        String access = jwtService.generateAccessToken(
                details,
                java.util.List.of("ADMIN"),
                java.util.List.of());
        tokenBlacklistService.createSession("logout.user", 900000L);

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        // Token should now be blacklisted
        assert tokenBlacklistService.isTokenBlacklisted(access);
    }

    // ---- forgot / reset password (smoke) ----

    @Test
    @DisplayName("POST /auth/forgot-password — always returns 200 regardless of email existence")
    void forgotPassword_anyEmail_returns200() throws Exception {
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("email", "nobody@test.com"));

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If the email exists, a reset link has been sent"));
    }
}


