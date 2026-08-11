package com.thdc.sems.domain.dashboard.service.impl;

import com.thdc.sems.application.dto.response.DashboardActivityItem;
import com.thdc.sems.application.dto.response.DashboardStatsResponse;
import com.thdc.sems.application.dto.response.LeaveAnalyticsResponse;
import com.thdc.sems.application.dto.response.ManagerDashboardStatsResponse;
import com.thdc.sems.application.dto.response.MyDashboardStatsResponse;
import com.thdc.sems.domain.attendance.model.Attendance;
import com.thdc.sems.domain.attendance.repository.AttendanceRepository;
import com.thdc.sems.domain.common.security.AttendanceScopeResolver;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.LeaveBalanceRepository;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
import com.thdc.sems.domain.notification.model.Notification;
import com.thdc.sems.domain.notification.repository.NotificationRepository;
import com.thdc.sems.domain.report.model.AuditLog;
import com.thdc.sems.domain.report.repository.AuditLogRepository;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for DashboardServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private AttendanceRepository attendanceRepository;
    @Mock private LeaveRequestRepository leaveRequestRepository;
    @Mock private LeaveBalanceRepository leaveBalanceRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AttendanceScopeResolver scopeResolver;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    private LocalDate today;

    @BeforeEach
    void setUp() {
        today = LocalDate.now();
    }

    // ------------------------------------------------------------------
    // getOrgStats
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getOrgStats — returns org-wide KPIs with correct calculations")
    void getOrgStats_Success() {
        LocalDate monthStart = today.withDayOfMonth(1);

        when(employeeRepository.count()).thenReturn(50L);
        when(employeeRepository.findByStatusAndDeletedFalse(
            Employee.EmployeeStatus.ACTIVE, Pageable.unpaged()))
            .thenReturn(new PageImpl<>(List.of(), Pageable.unpaged(), 45));

        // Today's attendance: 2 present-like (PRESENT + LATE)
        Attendance present = Attendance.builder()
            .status(Attendance.AttendanceStatus.PRESENT).isLate(false).build();
        Attendance late = Attendance.builder()
            .status(Attendance.AttendanceStatus.LATE).isLate(true).build();
        when(attendanceRepository.findByAttendanceDate(today))
            .thenReturn(List.of(present, late));

        // On leave today: 1
        when(leaveRequestRepository.findApprovedInRange(today, today))
            .thenReturn(List.of(mock(LeaveRequest.class)));

        // Pending approvals: 3
        when(leaveRequestRepository.findByStatusOrderByCreatedAtDesc(
            LeaveRequest.LeaveStatus.PENDING, Pageable.unpaged()))
            .thenReturn(new PageImpl<>(List.of(), Pageable.unpaged(), 3));

        // New hires this month: 2
        when(employeeRepository.findByDateOfJoiningBetweenAndDeletedFalse(
            monthStart, today, Pageable.unpaged()))
            .thenReturn(new PageImpl<>(List.of(), Pageable.unpaged(), 2));

        when(departmentRepository.count()).thenReturn(5L);

        // Monthly attendance for averageWorkingHours: 2 records (8h, 6h) → avg 7h
        Attendance wh1 = Attendance.builder().workingHours(8.0).build();
        Attendance wh2 = Attendance.builder().workingHours(6.0).build();
        when(attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(monthStart, today))
            .thenReturn(List.of(wh1, wh2));

        DashboardStatsResponse result = dashboardService.getOrgStats();

        assertThat(result).isNotNull();
        assertThat(result.getTotalEmployees()).isEqualTo(50L);
        assertThat(result.getActiveEmployees()).isEqualTo(45L);
        assertThat(result.getPresentToday()).isEqualTo(2L);  // PRESENT + LATE
        assertThat(result.getOnLeaveToday()).isEqualTo(1L);
        assertThat(result.getAbsentToday()).isEqualTo(42L);   // 45 - 2 - 1
        assertThat(result.getAttendanceRate()).isEqualTo(4.4); // round(2*100/45) = 4.4
        assertThat(result.getPendingApprovals()).isEqualTo(3L);
        assertThat(result.getNewHiresThisMonth()).isEqualTo(2L);
        assertThat(result.getDepartmentsCount()).isEqualTo(5L);
        assertThat(result.getAverageWorkingHours()).isEqualTo(7.0);
    }

    // ------------------------------------------------------------------
    // getManagerStats
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getManagerStats — returns team-scoped KPIs")
    void getManagerStats_Success() {
        CustomUserDetails principal = buildPrincipal("MANAGER", 10L);
        when(scopeResolver.teamEmployeeIds(10L)).thenReturn(List.of(1L, 2L));

        // Today's attendance: 1 present, 1 late (isLate=true)
        Attendance att1 = Attendance.builder()
            .employeeId(1L).status(Attendance.AttendanceStatus.PRESENT).isLate(false).build();
        Attendance att2 = Attendance.builder()
            .employeeId(2L).status(Attendance.AttendanceStatus.LATE).isLate(true).build();
        when(attendanceRepository.findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            List.of(1L, 2L), today, today))
            .thenReturn(List.of(att1, att2));

        // On leave today: 0
        when(leaveRequestRepository.findByEmployeeIdInAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            List.of(1L, 2L), LeaveRequest.LeaveStatus.APPROVED, today, today))
            .thenReturn(List.of());

        // Pending approvals for this manager: 1
        when(leaveRequestRepository.findByApproverIdAndStatusOrderByCreatedAtAsc(
            10L, LeaveRequest.LeaveStatus.PENDING))
            .thenReturn(List.of(mock(LeaveRequest.class)));

        // Leave days this month: 2 days
        LeaveRequest lr1 = LeaveRequest.builder().totalDays(1).build();
        LeaveRequest lr2 = LeaveRequest.builder().totalDays(1).build();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        when(leaveRequestRepository.findByEmployeeIdInAndStatusAndStartDateBetween(
            List.of(1L, 2L), LeaveRequest.LeaveStatus.APPROVED, monthStart, monthEnd))
            .thenReturn(List.of(lr1, lr2));

        ManagerDashboardStatsResponse result = dashboardService.getManagerStats(principal);

        assertThat(result).isNotNull();
        assertThat(result.getTeamSize()).isEqualTo(2L);
        assertThat(result.getPresentToday()).isEqualTo(2L); // PRESENT + LATE are present-like
        assertThat(result.getLateToday()).isEqualTo(1L);
        assertThat(result.getOnLeaveToday()).isEqualTo(0L);
        assertThat(result.getPendingApprovals()).isEqualTo(1L);
        assertThat(result.getTeamAttendanceRate()).isEqualTo(100.0); // round(2*100/2) = 100
        assertThat(result.getLeaveDaysThisMonth()).isEqualTo(2L);
    }

    @Test
    @DisplayName("getManagerStats — empty team returns zeroed stats")
    void getManagerStats_EmptyTeam() {
        CustomUserDetails principal = buildPrincipal("MANAGER", 10L);
        when(scopeResolver.teamEmployeeIds(10L)).thenReturn(List.of());
        when(leaveRequestRepository.findByApproverIdAndStatusOrderByCreatedAtAsc(
            10L, LeaveRequest.LeaveStatus.PENDING)).thenReturn(List.of());

        ManagerDashboardStatsResponse result = dashboardService.getManagerStats(principal);

        assertThat(result.getTeamSize()).isEqualTo(0L);
        assertThat(result.getPresentToday()).isEqualTo(0L);
        assertThat(result.getOnLeaveToday()).isEqualTo(0L);
        assertThat(result.getLeaveDaysThisMonth()).isEqualTo(0L);
    }

    // ------------------------------------------------------------------
    // getMyStats
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getMyStats — returns personal KPIs when employeeId is present")
    void getMyStats_Success() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);
        int year = today.getYear();
        LocalDate monthStart = today.withDayOfMonth(1);

        // Leave balance: 12 total
        LeaveBalance lb1 = LeaveBalance.builder().available(8).build();
        LeaveBalance lb2 = LeaveBalance.builder().available(4).build();
        when(leaveBalanceRepository.findByEmployeeIdAndYear(5L, year))
            .thenReturn(List.of(lb1, lb2));

        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.PRESENT, monthStart, today)).thenReturn(10L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.ON_LEAVE, monthStart, today)).thenReturn(2L);
        when(attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            5L, Attendance.AttendanceStatus.LATE, monthStart, today)).thenReturn(1L);
        when(leaveRequestRepository.countByEmployeeIdAndStatusAndYear(
            5L, LeaveRequest.LeaveStatus.PENDING, year)).thenReturn(1L);
        when(attendanceRepository.calculateTotalWorkingHours(5L, monthStart, today))
            .thenReturn(80.0);
        when(attendanceRepository.countByEmployeeIdAndAttendanceDateBetween(
            5L, monthStart, today)).thenReturn(15L);

        MyDashboardStatsResponse result = dashboardService.getMyStats(principal);

        assertThat(result).isNotNull();
        assertThat(result.getTotalLeaveBalance()).isEqualTo(12);
        assertThat(result.getPresentDays()).isEqualTo(10L);
        assertThat(result.getLeaveDays()).isEqualTo(2L);
        assertThat(result.getLateDays()).isEqualTo(1L);
        assertThat(result.getPendingMyLeaves()).isEqualTo(1L);
        assertThat(result.getWorkingHoursThisMonth()).isEqualTo(80.0);
        // rate = round((10+1)*100/15) = round(73.333) = 73.3
        assertThat(result.getAttendanceRate()).isEqualTo(73.3);
    }

    @Test
    @DisplayName("getMyStats — null employeeId returns empty stats")
    void getMyStats_NullEmployeeId() {
        User user = User.builder()
            .id(1L).username("noprofile").employeeId(null)
            .roles(new HashSet<>()).build();
        CustomUserDetails principal = new CustomUserDetails(user);

        MyDashboardStatsResponse result = dashboardService.getMyStats(principal);

        assertThat(result).isNotNull();
        assertThat(result.getTotalLeaveBalance()).isZero();
        assertThat(result.getPresentDays()).isZero();
    }

    // ------------------------------------------------------------------
    // getRecentActivity
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getRecentActivity — ADMIN returns org-wide audit logs")
    void getRecentActivity_AdminRole() {
        CustomUserDetails principal = buildPrincipal("ADMIN", 1L);

        AuditLog log1 = AuditLog.builder()
            .id(100L).action(AuditLog.AuditAction.CREATE).description("Created employee")
            .module("Employee").userName("admin").timestamp(LocalDateTime.now())
            .build();
        when(auditLogRepository.findTopNRecentActivity(20)).thenReturn(List.of(log1));

        List<DashboardActivityItem> result = dashboardService.getRecentActivity(principal);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAction()).isEqualTo("CREATE");
        assertThat(result.get(0).getDescription()).isEqualTo("Created employee");
        verify(auditLogRepository).findTopNRecentActivity(20);
    }

    @Test
    @DisplayName("getRecentActivity — MANAGER returns team-scoped audit logs")
    void getRecentActivity_ManagerRole() {
        CustomUserDetails principal = buildPrincipal("MANAGER", 10L);
        when(scopeResolver.teamEmployeeIds(10L)).thenReturn(List.of(1L, 2L));

        AuditLog log1 = AuditLog.builder()
            .id(200L).action(AuditLog.AuditAction.UPDATE).description("Updated leave")
            .module("Leave").userName("manager").timestamp(LocalDateTime.now())
            .build();
        when(auditLogRepository.findTopNRecentActivityByEmployeeIds(List.of(1L, 2L), 20))
            .thenReturn(List.of(log1));

        List<DashboardActivityItem> result = dashboardService.getRecentActivity(principal);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAction()).isEqualTo("UPDATE");
        verify(auditLogRepository).findTopNRecentActivityByEmployeeIds(List.of(1L, 2L), 20);
    }

    @Test
    @DisplayName("getRecentActivity — EMPLOYEE returns personal notifications")
    void getRecentActivity_EmployeeRole() {
        CustomUserDetails principal = buildPrincipal("EMPLOYEE", 5L);

        Notification notif = Notification.builder()
            .id(300L).type(Notification.NotificationType.LEAVE_APPROVED)
            .message("Your leave was approved").sentAt(LocalDateTime.now())
            .build();
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(
            5L, PageRequest.of(0, 20)))
            .thenReturn(new PageImpl<>(List.of(notif)));

        List<DashboardActivityItem> result = dashboardService.getRecentActivity(principal);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAction()).isEqualTo("LEAVE_APPROVED");
        assertThat(result.get(0).getDescription()).isEqualTo("Your leave was approved");
    }

    @Test
    @DisplayName("getRecentActivity — null principal returns empty list")
    void getRecentActivity_NullPrincipal() {
        List<DashboardActivityItem> result = dashboardService.getRecentActivity(null);
        assertThat(result).isEmpty();
    }

    // ------------------------------------------------------------------
    // getLeaveAnalytics
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getLeaveAnalytics — groups by type, month, and department")
    void getLeaveAnalytics_Success() {
        int year = today.getYear();
        LocalDate startDate = LocalDate.of(year, 1, 1);

        Employee emp1 = Employee.builder().id(1L).departmentId(10L).build();
        Employee emp2 = Employee.builder().id(2L).departmentId(20L).build();

        LeaveRequest cl1 = LeaveRequest.builder()
            .employeeId(1L).leaveType(LeaveRequest.LeaveType.CL)
            .startDate(startDate).endDate(startDate.plusDays(2))
            .totalDays(3).status(LeaveRequest.LeaveStatus.APPROVED).build();
        LeaveRequest sl1 = LeaveRequest.builder()
            .employeeId(2L).leaveType(LeaveRequest.LeaveType.SL)
            .startDate(startDate.plusMonths(1)).endDate(startDate.plusMonths(1))
            .totalDays(1).status(LeaveRequest.LeaveStatus.PENDING).build();

        when(leaveRequestRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class)))
            .thenReturn(List.of(cl1, sl1));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp1));
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(emp2));

        com.thdc.sems.domain.employee.model.Department dept1 =
            com.thdc.sems.domain.employee.model.Department.builder()
                .id(10L).name("Engineering").build();
        com.thdc.sems.domain.employee.model.Department dept2 =
            com.thdc.sems.domain.employee.model.Department.builder()
                .id(20L).name("Marketing").build();
        // deptNameCache is a HashMap → findAllById arg order is non-deterministic
        when(departmentRepository.findAllById(any())).thenReturn(List.of(dept1, dept2));

        LeaveAnalyticsResponse result = dashboardService.getLeaveAnalytics(year);

        assertThat(result).isNotNull();
        // byType: CL=3, SL=1
        assertThat(result.getByType()).hasSize(2);
        assertThat(result.getByType().get(0).getType()).isEqualTo("CL");
        assertThat(result.getByType().get(0).getDays()).isEqualTo(3);
        assertThat(result.getByType().get(1).getType()).isEqualTo("SL");
        assertThat(result.getByType().get(1).getDays()).isEqualTo(1);

        // byMonth: January=3, February=1
        assertThat(result.getByMonth()).hasSize(2);

        // byDepartment: Engineering approvedDays=3, Marketing pendingDays=1
        assertThat(result.getByDepartment()).hasSize(2);
    }

    @Test
    @DisplayName("getLeaveAnalytics — defaults to current year when null")
    void getLeaveAnalytics_DefaultYear() {
        when(leaveRequestRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class)))
            .thenReturn(List.of());

        LeaveAnalyticsResponse result = dashboardService.getLeaveAnalytics(null);

        assertThat(result).isNotNull();
        assertThat(result.getByType()).isEmpty();
        assertThat(result.getByMonth()).isEmpty();
        assertThat(result.getByDepartment()).isEmpty();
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
