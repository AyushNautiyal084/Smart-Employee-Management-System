package com.thdc.sems.domain.attendance.service.impl;

import com.thdc.sems.application.dto.request.AttendanceCreateRequest;
import com.thdc.sems.application.dto.response.AttendanceAnalyticsResponse;
import com.thdc.sems.application.dto.response.AttendanceResponse;
import com.thdc.sems.application.dto.response.AttendanceSummaryResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.AttendanceMapper;
import com.thdc.sems.domain.attendance.model.Attendance;
import com.thdc.sems.domain.attendance.repository.AttendanceRepository;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.security.AttendanceScopeResolver;
import com.thdc.sems.domain.employee.model.Department;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AttendanceServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class AttendanceServiceImplTest {

    @Mock private AttendanceRepository attendanceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private AttendanceMapper attendanceMapper;
    @Mock private AttendanceScopeResolver scopeResolver;

    @InjectMocks
    private AttendanceServiceImpl attendanceService;

    private LocalDate today;

    @BeforeEach
    void setUp() {
        today = LocalDate.now();
    }

    // ------------------------------------------------------------------
    // getAttendances
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getAttendances — ORG scope returns all records")
    void getAttendances_OrgScope() {
        CustomUserDetails principal = buildPrincipal("ADMIN", 1L);
        AttendanceScopeResolver.Scope orgScope =
            new AttendanceScopeResolver.Scope(AttendanceScopeResolver.ScopeType.ORG, null, List.of());
        when(scopeResolver.resolve(principal)).thenReturn(orgScope);

        Attendance att = Attendance.builder()
            .id(1L).employeeId(10L).attendanceDate(today)
            .status(Attendance.AttendanceStatus.PRESENT).build();
        Page<Attendance> page = new PageImpl<>(List.of(att), PageRequest.of(0, 20), 1);
        when(attendanceRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        Employee emp = Employee.builder().id(10L).firstName("John").lastName("Doe")
            .employeeCode("EMP001").departmentId(5L).build();
        when(employeeRepository.findAllById(List.of(10L))).thenReturn(List.of(emp));

        Department dept = Department.builder().id(5L).name("Engineering").build();
        when(departmentRepository.findAllById(List.of(5L))).thenReturn(List.of(dept));

        AttendanceResponse resp = AttendanceResponse.builder().id(1L).build();
        when(attendanceMapper.toResponse(eq(att), eq("John Doe"), eq("Engineering"), eq("EMP001")))
            .thenReturn(resp);

        PagedResponse<AttendanceResponse> result =
            attendanceService.getAttendances(0, 20, null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("getAttendances — SELF scope filters to own employee ID")
    void getAttendances_SelfScope() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);
        AttendanceScopeResolver.Scope selfScope =
            new AttendanceScopeResolver.Scope(AttendanceScopeResolver.ScopeType.SELF, 5L, List.of());
        when(scopeResolver.resolve(principal)).thenReturn(selfScope);

        when(attendanceRepository.findAll(any(Specification.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        PagedResponse<AttendanceResponse> result =
            attendanceService.getAttendances(0, 20, null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
    }

    // ------------------------------------------------------------------
    // createAttendance
    // ------------------------------------------------------------------

    @Test
    @DisplayName("createAttendance — privileged user can record for another employee")
    void createAttendance_PrivilegedUser() {
        CustomUserDetails principal = buildPrincipal("ADMIN", 1L);
        AttendanceCreateRequest request = AttendanceCreateRequest.builder()
            .employeeId(10L)
            .checkInTime(LocalTime.of(9, 0))
            .build();

        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(10L, today))
            .thenReturn(Optional.empty());

        Attendance saved = Attendance.builder()
            .id(1L).employeeId(10L).attendanceDate(today)
            .status(Attendance.AttendanceStatus.PRESENT).build();
        when(attendanceRepository.save(any(Attendance.class))).thenReturn(saved);

        Employee emp = Employee.builder().id(10L).firstName("Jane").lastName("Smith")
            .employeeCode("EMP010").departmentId(5L).build();
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(emp));
        Department dept = Department.builder().id(5L).name("Sales").build();
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(dept));

        AttendanceResponse resp = AttendanceResponse.builder().id(1L).employeeId(10L).build();
        when(attendanceMapper.toResponse(eq(saved), eq("Jane Smith"), eq("Sales"), eq("EMP010")))
            .thenReturn(resp);

        AttendanceResponse result = attendanceService.createAttendance(request, principal);

        assertThat(result).isNotNull();
        assertThat(result.getEmployeeId()).isEqualTo(10L);
        verify(attendanceRepository).save(any(Attendance.class));
    }

    @Test
    @DisplayName("createAttendance — non-privileged user is forced to record for self")
    void createAttendance_NonPrivilegedForcedToSelf() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);
        AttendanceCreateRequest request = AttendanceCreateRequest.builder()
            .employeeId(99L) // attempt to record for another employee
            .checkInTime(LocalTime.of(8, 30))
            .build();

        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(5L, today))
            .thenReturn(Optional.empty());

        Attendance saved = Attendance.builder()
            .id(1L).employeeId(5L).attendanceDate(today).build();
        when(attendanceRepository.save(any(Attendance.class))).thenReturn(saved);

        Employee emp = Employee.builder().id(5L).firstName("John").lastName("Doe")
            .employeeCode("EMP005").build();
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(emp));

        AttendanceResponse resp = AttendanceResponse.builder().id(1L).employeeId(5L).build();
        when(attendanceMapper.toResponse(eq(saved), eq("John Doe"), isNull(), eq("EMP005")))
            .thenReturn(resp);

        AttendanceResponse result = attendanceService.createAttendance(request, principal);

        // Should have overridden employeeId to 5L (self)
        assertThat(result.getEmployeeId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("createAttendance — throws exception when no employee linked")
    void createAttendance_NoEmployeeLinked() {
        User user = User.builder()
            .id(1L).username("nolink").employeeId(null)
            .roles(new HashSet<>()).build();
        CustomUserDetails principal = new CustomUserDetails(user);
        AttendanceCreateRequest request = AttendanceCreateRequest.builder().build();

        assertThatThrownBy(() -> attendanceService.createAttendance(request, principal))
            .isInstanceOf(BusinessRuleViolationException.class)
            .hasMessageContaining("No employee profile");
    }

    @Test
    @DisplayName("createAttendance — late detection from check-in time after 9:00")
    void createAttendance_LateDetection() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);
        AttendanceCreateRequest request = AttendanceCreateRequest.builder()
            .checkInTime(LocalTime.of(9, 30))  // 30 min late
            .build();

        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(5L, today))
            .thenReturn(Optional.empty());

        Attendance saved = Attendance.builder()
            .id(1L).employeeId(5L).attendanceDate(today).build();
        when(attendanceRepository.save(any(Attendance.class))).thenReturn(saved);

        Employee emp = Employee.builder().id(5L).firstName("John").lastName("Doe")
            .employeeCode("EMP005").build();
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(emp));

        AttendanceResponse resp = AttendanceResponse.builder().id(1L).build();
        when(attendanceMapper.toResponse(eq(saved), eq("John Doe"), isNull(), eq("EMP005")))
            .thenReturn(resp);

        attendanceService.createAttendance(request, principal);

        verify(attendanceRepository).save(argThat(a -> Boolean.TRUE.equals(a.getIsLate())));
    }

    // ------------------------------------------------------------------
    // getMySummary
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getMySummary — returns personal attendance summary")
    void getMySummary_Success() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);
        LocalDate start = today.withDayOfMonth(1);

        when(attendanceRepository.countByEmployeeIdAndAttendanceDateBetween(
            5L, start, today)).thenReturn(20L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.PRESENT, start, today)).thenReturn(15L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.LATE, start, today)).thenReturn(2L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.HALF_DAY, start, today)).thenReturn(1L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.ON_LEAVE, start, today)).thenReturn(1L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.WORK_FROM_HOME, start, today)).thenReturn(1L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.ABSENT, start, today)).thenReturn(0L);
        when(attendanceRepository.calculateTotalWorkingHours(5L, start, today))
            .thenReturn(160.0);

        AttendanceSummaryResponse result = attendanceService.getMySummary(null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getTotalDays()).isEqualTo(20L);
        assertThat(result.getPresentDays()).isEqualTo(15L);
        assertThat(result.getLateDays()).isEqualTo(2L);
        assertThat(result.getHalfDays()).isEqualTo(1L);
        assertThat(result.getLeaveDays()).isEqualTo(1L);
        assertThat(result.getWorkFromHomeDays()).isEqualTo(1L);
        assertThat(result.getAbsentDays()).isEqualTo(0L);
        assertThat(result.getTotalWorkingHours()).isEqualByComparingTo(BigDecimal.valueOf(160.0));
        // rate = round((15+2+1+1)*1000/20)/10 = round(950)/10 = 95.0
        assertThat(result.getAttendanceRate()).isEqualTo(95.0);
    }

    @Test
    @DisplayName("getMySummary — null employeeId returns empty summary")
    void getMySummary_NullEmployeeId() {
        User user = User.builder()
            .id(1L).username("nolink").employeeId(null)
            .roles(new HashSet<>()).build();
        CustomUserDetails principal = new CustomUserDetails(user);

        AttendanceSummaryResponse result = attendanceService.getMySummary(null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getTotalWorkingHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getTotalDays()).isZero();
    }

    // ------------------------------------------------------------------
    // getAnalytics
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getAnalytics — ORG scope fetches all attendance in range")
    void getAnalytics_OrgScope() {
        CustomUserDetails principal = buildPrincipal("ADMIN", 1L);
        AttendanceScopeResolver.Scope orgScope =
            new AttendanceScopeResolver.Scope(AttendanceScopeResolver.ScopeType.ORG, null, List.of());
        when(scopeResolver.resolve(principal)).thenReturn(orgScope);

        LocalDate from = today.minusDays(29);
        LocalDate to = today;

        Attendance att1 = Attendance.builder()
            .attendanceDate(today).status(Attendance.AttendanceStatus.PRESENT)
            .workingHours(8.0).build();
        when(attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(from, to))
            .thenReturn(List.of(att1));

        AttendanceAnalyticsResponse result = attendanceService.getAnalytics(null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getFrom()).isEqualTo(from);
        assertThat(result.getTo()).isEqualTo(to);
        assertThat(result.getSummary()).isNotNull();
        assertThat(result.getSummary().getPresent()).isEqualTo(1L);
        assertThat(result.getSummary().getTotalWorkingHours())
            .isEqualByComparingTo(BigDecimal.valueOf(8.0));
    }

    @Test
    @DisplayName("getAnalytics — TEAM scope filters to team member IDs")
    void getAnalytics_TeamScope() {
        CustomUserDetails principal = buildPrincipal("MANAGER", 10L);
        AttendanceScopeResolver.Scope teamScope =
            new AttendanceScopeResolver.Scope(
                AttendanceScopeResolver.ScopeType.TEAM, 10L, List.of(1L, 2L));
        when(scopeResolver.resolve(principal)).thenReturn(teamScope);

        LocalDate from = today.minusDays(29);
        LocalDate to = today;

        Attendance att1 = Attendance.builder()
            .attendanceDate(today).status(Attendance.AttendanceStatus.LATE)
            .workingHours(7.0).build();
        when(attendanceRepository.findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            List.of(1L, 2L), from, to))
            .thenReturn(List.of(att1));

        AttendanceAnalyticsResponse result = attendanceService.getAnalytics(null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getSummary().getLate()).isEqualTo(1L);
    }

    @Test
    @DisplayName("getAnalytics — SELF scope with null employee returns empty")
    void getAnalytics_SelfScopeNullId() {
        User user = User.builder()
            .id(1L).username("nolink").employeeId(null)
            .roles(new HashSet<>()).build();
        CustomUserDetails principal = new CustomUserDetails(user);
        AttendanceScopeResolver.Scope selfScope =
            new AttendanceScopeResolver.Scope(
                AttendanceScopeResolver.ScopeType.SELF, null, List.of());
        when(scopeResolver.resolve(principal)).thenReturn(selfScope);

        AttendanceAnalyticsResponse result = attendanceService.getAnalytics(null, null, principal);

        assertThat(result).isNotNull();
        assertThat(result.getSummary().getTotalRecords()).isZero();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private CustomUserDetails buildPrincipal(String roleName, Long employeeId) {
        Role role = Role.builder()
            .id(1L).name(roleName).permissions(new HashSet<>()).build();
        Set<Role> roles = new HashSet<>();
        roles.add(role);
        User user = User.builder()
            .id(employeeId).username(roleName.toLowerCase())
            .employeeId(employeeId).roles(roles).build();
        return new CustomUserDetails(user);
    }
}
