package com.thdc.sems.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thdc.sems.application.dto.request.LeaveActionRequest;
import com.thdc.sems.application.dto.request.LeaveRequestCreateRequest;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.LeaveBalanceRepository;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for LeaveRequestController — validates the full
 * leave-apply / balance / approve / reject lifecycle against a real database.
 *
 * <p>Leave endpoints require a {@code CustomUserDetails} principal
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
class LeaveRequestControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired private LeaveRequestRepository leaveRequestRepository;
    @Autowired private JwtService jwtService;
    @Autowired private TokenBlacklistService tokenBlacklistService;
    @Autowired private EntityManager entityManager;

    private static final String TEST_USERNAME = "leave.emp";
    private static final Long TEST_EMPLOYEE_ID = 800L;
    private static final String MANAGER_USERNAME = "leave.mgr";
    private static final Long MANAGER_EMPLOYEE_ID = 801L;

    private String employeeBearerToken;
    private String managerBearerToken;

    @BeforeEach
    void setUp() {
        // Roles may not be seeded in test database (Flyway disabled) - create if not exists
        Role empRole = roleRepository.findByName("EMPLOYEE").orElseGet(() ->
                roleRepository.save(Role.builder().name("EMPLOYEE").description("Self-service: own attendance, leave, payslips").active(true).build()));
        Role hrRole = roleRepository.findByName("HR").orElseGet(() ->
                roleRepository.save(Role.builder().name("HR").description("Human Resources: employee lifecycle, attendance, leave").active(true).build()));

        // Seed employee user
        Employee employee = Employee.builder()
                .id(TEST_EMPLOYEE_ID)
                .employeeCode("LEA001")
                .firstName("Leave")
                .lastName("Emp")
                .email("leave.emp@test.com")
                .dateOfJoining(LocalDate.now().minusYears(1))
                .gender(Employee.Gender.MALE)
                .status(Employee.EmployeeStatus.ACTIVE)
                .reportingManagerId(MANAGER_EMPLOYEE_ID)
                .build();
        employeeRepository.save(employee);
        User employeeUser = userRepository.save(User.builder()
                .username(TEST_USERNAME)
                .password("encoded")
                .email("leave.emp@test.com")
                .employeeId(TEST_EMPLOYEE_ID)
                .roles(Set.of(empRole))
                .enabled(true)
                .build());

        // Seed manager user (has HR role → can approve)
        Employee manager = Employee.builder()
                .id(MANAGER_EMPLOYEE_ID)
                .employeeCode("LEA002")
                .firstName("Leave")
                .lastName("Mgr")
                .email("leave.mgr@test.com")
                .dateOfJoining(LocalDate.now().minusYears(2))
                .gender(Employee.Gender.MALE)
                .status(Employee.EmployeeStatus.ACTIVE)
                .build();
        employeeRepository.save(manager);
        User managerUser = userRepository.save(User.builder()
                .username(MANAGER_USERNAME)
                .password("encoded")
                .email("leave.mgr@test.com")
                .employeeId(MANAGER_EMPLOYEE_ID)
                .roles(Set.of(hrRole))
                .enabled(true)
                .build());

        // Generate JWT tokens for employee and manager
        CustomUserDetails employeeDetails = new CustomUserDetails(employeeUser);
        employeeBearerToken = jwtService.generateAccessToken(
                employeeDetails, List.of("EMPLOYEE"), List.of());
        tokenBlacklistService.createSession(TEST_USERNAME, 900_000L);

        CustomUserDetails managerDetails = new CustomUserDetails(managerUser);
        managerBearerToken = jwtService.generateAccessToken(
                managerDetails, List.of("HR"), List.of());
        tokenBlacklistService.createSession(MANAGER_USERNAME, 900_000L);

        // Seed CL balance for current year
        leaveBalanceRepository.save(LeaveBalance.builder()
                .employeeId(TEST_EMPLOYEE_ID)
                .leaveTypeId(1L) // CL = ordinal 0 + 1
                .leaveType(LeaveRequest.LeaveType.CL)
                .year(LocalDate.now().getYear())
                .openingBalance(12)
                .used(0)
                .pending(0)
                .build());
    }

    // ---- helpers ----

    /** Returns a weekday ≥ 30 days from now so leave dates are always in the future. */
    private static LocalDate futureWeekday() {
        LocalDate candidate = LocalDate.now().plusDays(30);
        while (candidate.getDayOfWeek() == DayOfWeek.SATURDAY || candidate.getDayOfWeek() == DayOfWeek.SUNDAY) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    // ---- security boundaries ----

    @Test
    @DisplayName("GET /leave/requests — unauthenticated returns 401")
    void listLeaves_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/leave/requests"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /leave/requests — unauthenticated returns 401")
    void createLeaveRequest_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/leave/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ---- create leave request ----

    @Test
    @DisplayName("POST /leave/requests — valid request returns 201 with PENDING status")
    void createLeaveRequest_valid_returns201() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequestCreateRequest req = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .reason("Family event")
                .isHalfDay(false)
                .build();

        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.leaveType").value("CL"))
                .andExpect(jsonPath("$.data.totalDays").value(1))
                .andExpect(jsonPath("$.data.reason").value("Family event"))
                .andExpect(jsonPath("$.data.employeeId").value(TEST_EMPLOYEE_ID.intValue()));
    }

    @Test
    @DisplayName("POST /leave/requests — start after end returns 422")
    void createLeaveRequest_invalidDates_returns422() throws Exception {
        LeaveRequestCreateRequest req = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2030, 12, 5))
                .endDate(LocalDate.of(2030, 12, 1))
                .isHalfDay(false)
                .build();

        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("INVALID_LEAVE_DATES"));
    }

    @Test
    @DisplayName("POST /leave/requests — weekend-only dates returns 422")
    void createLeaveRequest_weekendOnly_returns422() throws Exception {
        // Find next Saturday
        LocalDate sat = LocalDate.now().plusDays(30);
        while (sat.getDayOfWeek() != DayOfWeek.SATURDAY) sat = sat.plusDays(1);
        LocalDate sun = sat.plusDays(1);

        LeaveRequestCreateRequest req = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(sat)
                .endDate(sun)
                .isHalfDay(false)
                .build();

        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("NO_WORKING_DAYS"));
    }

    @Test
    @DisplayName("POST /leave/requests — multi-day span counts only weekdays")
    void createLeaveRequest_multiday_countsWeekdays() throws Exception {
        // Monday to Friday same week
        LocalDate mon = LocalDate.now().plusDays(30);
        while (mon.getDayOfWeek() != DayOfWeek.MONDAY) mon = mon.plusDays(1);
        LocalDate fri = mon.plusDays(4);

        LeaveRequestCreateRequest req = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(mon)
                .endDate(fri)
                .reason("Week off")
                .isHalfDay(false)
                .build();

        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalDays").value(5));
    }

    @Test
    @DisplayName("POST /leave/requests — half-day on multi-day dates returns 422")
    void createLeaveRequest_halfDayMultiDay_returns422() throws Exception {
        LocalDate mon = LocalDate.now().plusDays(30);
        while (mon.getDayOfWeek() != DayOfWeek.MONDAY) mon = mon.plusDays(1);

        LeaveRequestCreateRequest req = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(mon)
                .endDate(mon.plusDays(1))
                .isHalfDay(true)
                .halfDayType("FIRST_HALF")
                .build();

        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("INVALID_HALF_DAY"));
    }

    // ---- duplicate leave ----

    @Test
    @DisplayName("POST /leave/requests — overlapping period returns 422")
    void createLeaveRequest_overlap_returns422() throws Exception {
        LocalDate start = futureWeekday();

        // First request succeeds
        LeaveRequestCreateRequest req1 = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .reason("First")
                .isHalfDay(false)
                .build();
        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        // Overlapping request fails
        LeaveRequestCreateRequest req2 = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start.plusDays(1))
                .reason("Second")
                .isHalfDay(false)
                .build();
        mockMvc.perform(post("/api/v1/leave/requests")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("LEAVE_OVERLAP"));
    }

    // ---- balance ----

    @Test
    @DisplayName("GET /leave/requests/balance — returns all leave types for current year")
    void getLeaveBalance_success() throws Exception {
        mockMvc.perform(get("/api/v1/leave/requests/balance")
                        .header("Authorization", "Bearer " + employeeBearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(8)); // all LeaveType values
    }

    // ---- approve / reject ----

    @Test
    @DisplayName("PUT /leave/requests/{id}/approve — non-pending request returns 422")
    void approveLeave_notPending_returns422() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .employeeId(TEST_EMPLOYEE_ID)
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .totalDays(1)
                .status(LeaveRequest.LeaveStatus.APPROVED) // already approved
                .approverId(MANAGER_EMPLOYEE_ID)
                .build());

        LeaveActionRequest action = LeaveActionRequest.builder()
                .approvalRemarks("Sure")
                .build();

        mockMvc.perform(put("/api/v1/leave/requests/" + lr.getId() + "/approve")
                        .header("Authorization", "Bearer " + managerBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(action)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("INVALID_LEAVE_STATUS"));
    }

    @Test
    @DisplayName("PUT /leave/requests/{id}/reject — no reason returns 422")
    void rejectLeave_noReason_returns422() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .employeeId(TEST_EMPLOYEE_ID)
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .totalDays(1)
                .status(LeaveRequest.LeaveStatus.PENDING)
                .approverId(MANAGER_EMPLOYEE_ID)
                .build());

        LeaveActionRequest action = LeaveActionRequest.builder().build(); // no reason

        mockMvc.perform(put("/api/v1/leave/requests/" + lr.getId() + "/reject")
                        .header("Authorization", "Bearer " + managerBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(action)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("REJECTION_REASON_REQUIRED"));
    }

    @Test
    @DisplayName("PUT /leave/requests/{id}/reject — valid reason returns 200 REJECTED")
    void rejectLeave_validReason_returns200() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .employeeId(TEST_EMPLOYEE_ID)
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .totalDays(1)
                .status(LeaveRequest.LeaveStatus.PENDING)
                .approverId(MANAGER_EMPLOYEE_ID)
                .build());

        LeaveActionRequest action = LeaveActionRequest.builder()
                .rejectionReason("Insufficient coverage")
                .build();

        mockMvc.perform(put("/api/v1/leave/requests/" + lr.getId() + "/reject")
                        .header("Authorization", "Bearer " + managerBearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(action)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.rejectionReason").value("Insufficient coverage"));
    }

    // ---- cancel ----

    @Test
    @DisplayName("PUT /leave/requests/{id}/cancel — owner can cancel own pending request")
    void cancelLeave_ownPending_returns200() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .employeeId(TEST_EMPLOYEE_ID)
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .totalDays(1)
                .status(LeaveRequest.LeaveStatus.PENDING)
                .approverId(MANAGER_EMPLOYEE_ID)
                .build());

        mockMvc.perform(put("/api/v1/leave/requests/" + lr.getId() + "/cancel")
                        .header("Authorization", "Bearer " + employeeBearerToken)
                        .param("reason", "Change of plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("PUT /leave/requests/{id}/cancel — non-owner is denied (AccessDenied → 403)")
    void cancelLeave_notOwner_returns403() throws Exception {
        LocalDate start = futureWeekday();
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .employeeId(TEST_EMPLOYEE_ID) // owned by leave.emp, not leave.mgr
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(start)
                .endDate(start)
                .totalDays(1)
                .status(LeaveRequest.LeaveStatus.PENDING)
                .approverId(MANAGER_EMPLOYEE_ID)
                .build());

        mockMvc.perform(put("/api/v1/leave/requests/" + lr.getId() + "/cancel")
                        .header("Authorization", "Bearer " + managerBearerToken)
                        .param("reason", "Trying to cancel someone else's leave"))
                .andExpect(status().isForbidden());
    }
}