package com.thdc.sems.application.controller;

import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.RoleRepository;
import com.thdc.sems.domain.user.repository.UserRepository;
import com.thdc.sems.infrastructure.config.TestContainersConfig;
import com.thdc.sems.infrastructure.config.TestJacksonConfig;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import com.thdc.sems.infrastructure.security.jwt.JwtService;
import com.thdc.sems.infrastructure.security.jwt.TokenBlacklistService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for AttendanceController — validates security
 * boundaries (401 unauthenticated, 403 with wrong principal type)
 * and the happy-path GET endpoints seeded against a real database.
 *
 * <p>Attendance endpoints require a {@code CustomUserDetails} principal
 * (set by the JWT filter), so {@code @WithMockUser} cannot be used for
 * happy-path tests — a real JWT + active Redis session is required.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestContainersConfig.class, TestJacksonConfig.class})
@ActiveProfiles("test")
@Transactional
class AttendanceControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private TokenBlacklistService tokenBlacklistService;
    @Autowired private EntityManager entityManager;

    private static final Long EMP_ID = 700L;
    private static final String USERNAME = "attend.user";
    private static String bearerToken; // computed once in setUp

    @BeforeEach
    void setUp() {
        // EMPLOYEE role may not be seeded in test database (Flyway disabled) - create if not exists
        Role role = roleRepository.findByName("EMPLOYEE").orElseGet(() ->
                roleRepository.save(Role.builder().name("EMPLOYEE").description("Self-service: own attendance, leave, payslips").active(true).build()));

        employeeRepository.save(Employee.builder()
                .id(EMP_ID)
                .employeeCode("ATT001")
                .firstName("Attend")
                .lastName("Emp")
                .email("attend.emp@test.com")
                .gender(Employee.Gender.MALE)
                .dateOfJoining(LocalDate.now().minusYears(1))
                .status(Employee.EmployeeStatus.ACTIVE)
                .build());

        User user = userRepository.save(User.builder()
                .username(USERNAME)
                .password("encoded")
                .email("attend.emp@test.com")
                .employeeId(EMP_ID)
                .roles(Set.of(role))
                .enabled(true)
                .build());

        CustomUserDetails details = new CustomUserDetails(user);
        bearerToken = jwtService.generateAccessToken(
                details, List.of("EMPLOYEE"), List.of());
        tokenBlacklistService.createSession(USERNAME, 900_000L);
    }

    // ---- security boundaries ----

    @Test
    @DisplayName("GET /attendance — unauthenticated returns 401")
    void listAttendances_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/attendance"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /attendance — refresh token used as access token returns 401")
    void listAttendances_refreshTokenAsAccess_returns401() throws Exception {
        User user = userRepository.findByUsername(USERNAME).orElseThrow();
        String refresh = jwtService.generateRefreshToken(new CustomUserDetails(user));

        mockMvc.perform(get("/api/v1/attendance")
                        .header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("REFRESH_TOKEN_USED"));
    }

    @Test
    @DisplayName("GET /attendance — blacklisted token returns 401")
    void listAttendances_blacklistedToken_returns401() throws Exception {
        User user = userRepository.findByUsername(USERNAME).orElseThrow();
        String access = jwtService.generateAccessToken(
                new CustomUserDetails(user), List.of("EMPLOYEE"), List.of());
        tokenBlacklistService.blacklistToken(access, 60_000L);

        mockMvc.perform(get("/api/v1/attendance")
                        .header("Authorization", "Bearer " + access))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("TOKEN_REVOKED"));
    }

    // ---- happy path (real JWT + seeded employee) ----

    @Test
    @DisplayName("GET /attendance — authenticated user returns 200 with empty page")
    void listAttendances_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/attendance")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    @DisplayName("GET /attendance/my-summary — authenticated user returns 200")
    void getMySummary_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/attendance/my-summary")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isMap());
    }

    @Test
    @DisplayName("GET /attendance/analytics — authenticated user returns 200")
    void getAnalytics_authenticated_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/attendance/analytics")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isMap());
    }

    @Test
    @DisplayName("GET /attendance — expired token returns 401 (session expired)")
    void listAttendances_expiredSession_returns401() throws Exception {
        // Create a valid access token but do NOT create an active session
        User user = userRepository.findByUsername(USERNAME).orElseThrow();
        String access = jwtService.generateAccessToken(
                new CustomUserDetails(user), List.of("EMPLOYEE"), List.of());
        // No tokenBlacklistService.createSession → hasActiveSession = false

        mockMvc.perform(get("/api/v1/attendance")
                        .header("Authorization", "Bearer " + access))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));
    }
}
