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
import com.thdc.sems.domain.dashboard.service.DashboardService;
import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.LeaveBalanceRepository;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
import com.thdc.sems.domain.notification.model.Notification;
import com.thdc.sems.domain.notification.repository.NotificationRepository;
import com.thdc.sems.domain.report.model.AuditLog;
import com.thdc.sems.domain.report.repository.AuditLogRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementation of DashboardService providing role-scoped dashboard data.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationRepository notificationRepository;
    private final AttendanceScopeResolver scopeResolver;

    private static final int ACTIVITY_LIMIT = 20;

    // ------------------------------------------------------------------
    // Org-wide stats
    // ------------------------------------------------------------------

    @Override
    public DashboardStatsResponse getOrgStats() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        long totalEmployees = employeeRepository.count();
        long activeEmployees = employeeRepository
            .findByStatusAndDeletedFalse(Employee.EmployeeStatus.ACTIVE, Pageable.unpaged())
            .getTotalElements();

        List<Attendance> todayAttendance = attendanceRepository.findByAttendanceDate(today);
        long presentToday = todayAttendance.stream()
            .filter(a -> isPresentLike(a.getStatus()))
            .count();
        long onLeaveToday = leaveRequestRepository.findApprovedInRange(today, today).size();
        long absentToday = Math.max(0, activeEmployees - presentToday - onLeaveToday);
        double attendanceRate = activeEmployees > 0
            ? round(presentToday * 100.0 / activeEmployees) : 0.0;

        long pendingApprovals = leaveRequestRepository
            .findByStatusOrderByCreatedAtDesc(LeaveRequest.LeaveStatus.PENDING, Pageable.unpaged())
            .getTotalElements();

        long newHiresThisMonth = employeeRepository
            .findByDateOfJoiningBetweenAndDeletedFalse(monthStart, today, Pageable.unpaged())
            .getTotalElements();

        long departmentsCount = departmentRepository.count();
        double avgWorkingHours = averageWorkingHours(
            attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(monthStart, today));

        return DashboardStatsResponse.builder()
            .totalEmployees(totalEmployees)
            .activeEmployees(activeEmployees)
            .presentToday(presentToday)
            .absentToday(absentToday)
            .onLeaveToday(onLeaveToday)
            .attendanceRate(attendanceRate)
            .pendingApprovals(pendingApprovals)
            .newHiresThisMonth(newHiresThisMonth)
            .departmentsCount(departmentsCount)
            .averageWorkingHours(avgWorkingHours)
            .build();
    }

    // ------------------------------------------------------------------
    // Manager stats
    // ------------------------------------------------------------------

    @Override
    public ManagerDashboardStatsResponse getManagerStats(CustomUserDetails principal) {
        LocalDate today = LocalDate.now();
        Long managerEmployeeId = principal != null ? principal.getEmployeeId() : null;
        List<Long> teamIds = scopeResolver.teamEmployeeIds(managerEmployeeId);
        long teamSize = teamIds.size();

        List<Attendance> todayAttendance = teamIds.isEmpty() ? List.of()
            : attendanceRepository.findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(teamIds, today, today);
        long presentToday = todayAttendance.stream()
            .filter(a -> isPresentLike(a.getStatus()))
            .count();
        long lateToday = todayAttendance.stream()
            .filter(a -> Boolean.TRUE.equals(a.getIsLate()))
            .count();

        long onLeaveToday = teamIds.isEmpty() ? 0
            : leaveRequestRepository.findByEmployeeIdInAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                teamIds, LeaveRequest.LeaveStatus.APPROVED, today, today)
                .size();

        long pendingApprovals = managerEmployeeId != null
            ? leaveRequestRepository
                .findByApproverIdAndStatusOrderByCreatedAtAsc(managerEmployeeId, LeaveRequest.LeaveStatus.PENDING)
                .size()
            : 0;

        double teamAttendanceRate = teamSize > 0
            ? round(presentToday * 100.0 / teamSize) : 0.0;

        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        long leaveDaysThisMonth = 0;
        if (!teamIds.isEmpty()) {
            List<LeaveRequest> monthLeaves = leaveRequestRepository
                .findByEmployeeIdInAndStatusAndStartDateBetween(
                    teamIds, LeaveRequest.LeaveStatus.APPROVED, monthStart, monthEnd);
            leaveDaysThisMonth = monthLeaves.stream()
                .mapToInt(LeaveRequest::getTotalDays)
                .sum();
        }

        return ManagerDashboardStatsResponse.builder()
            .teamSize(teamSize)
            .presentToday(presentToday)
            .onLeaveToday(onLeaveToday)
            .pendingApprovals(pendingApprovals)
            .teamAttendanceRate(teamAttendanceRate)
            .lateToday(lateToday)
            .leaveDaysThisMonth(leaveDaysThisMonth)
            .build();
    }

    // ------------------------------------------------------------------
    // Personal stats
    // ------------------------------------------------------------------

    @Override
    public MyDashboardStatsResponse getMyStats(CustomUserDetails principal) {
        Long employeeId = principal != null ? principal.getEmployeeId() : null;
        if (employeeId == null) {
            return MyDashboardStatsResponse.builder().build();
        }
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        int year = today.getYear();

        int totalLeaveBalance = leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, year)
            .stream()
            .mapToInt(LeaveBalance::getAvailable)
            .sum();

        long presentDays = attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            employeeId, Attendance.AttendanceStatus.PRESENT, monthStart, today);
        long leaveDays = attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            employeeId, Attendance.AttendanceStatus.ON_LEAVE, monthStart, today);
        long lateDays = attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            employeeId, Attendance.AttendanceStatus.LATE, monthStart, today);
        long pendingMyLeaves = leaveRequestRepository.countByEmployeeIdAndStatusAndYear(
            employeeId, LeaveRequest.LeaveStatus.PENDING, year);

        Double wh = attendanceRepository.calculateTotalWorkingHours(employeeId, monthStart, today);
        double workingHoursThisMonth = wh != null ? round2(wh) : 0.0;

        long totalRecords = attendanceRepository.countByEmployeeIdAndAttendanceDateBetween(
            employeeId, monthStart, today);
        double attendanceRate = totalRecords > 0
            ? round((presentDays + lateDays) * 100.0 / totalRecords) : 0.0;

        return MyDashboardStatsResponse.builder()
            .totalLeaveBalance(totalLeaveBalance)
            .presentDays(presentDays)
            .leaveDays(leaveDays)
            .lateDays(lateDays)
            .pendingMyLeaves(pendingMyLeaves)
            .workingHoursThisMonth(workingHoursThisMonth)
            .attendanceRate(attendanceRate)
            .build();
    }

    // ------------------------------------------------------------------
    // Recent activity
    // ------------------------------------------------------------------

    @Override
    public List<DashboardActivityItem> getRecentActivity(CustomUserDetails principal) {
        if (principal == null) {
            return List.of();
        }
        if (principal.hasRole("ADMIN") || principal.hasRole("HR") || principal.hasRole("SUPER_ADMIN")) {
            List<AuditLog> logs = auditLogRepository.findTopNRecentActivity(ACTIVITY_LIMIT);
            return toAuditActivityItems(logs);
        }
        if (principal.hasRole("MANAGER")) {
            List<Long> teamIds = scopeResolver.teamEmployeeIds(principal.getEmployeeId());
            List<AuditLog> logs = teamIds.isEmpty()
                ? List.of()
                : auditLogRepository.findTopNRecentActivityByEmployeeIds(teamIds, ACTIVITY_LIMIT);
            return toAuditActivityItems(logs);
        }
        Long userId = principal.getUserId();
        List<Notification> notifications = notificationRepository
            .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, ACTIVITY_LIMIT))
            .getContent();
        return toNotificationActivityItems(notifications);
    }

    // ------------------------------------------------------------------
    // Leave analytics
    // ------------------------------------------------------------------

    @Override
    public LeaveAnalyticsResponse getLeaveAnalytics(Integer year) {
        int reportYear = year != null ? year : LocalDate.now().getYear();

        List<LeaveRequest> leaves = leaveRequestRepository.findAll(byYearAndStatus(reportYear));

        Map<LeaveRequest.LeaveType, Integer> byType = new LinkedHashMap<>();
        Map<Integer, Integer> byMonth = new LinkedHashMap<>();
        Map<Long, int[]> deptApprovedPending = new LinkedHashMap<>();   // deptId → [approved, pending]
        Map<Long, String> deptNameCache = new HashMap<>();

        for (LeaveRequest lr : leaves) {
            byType.merge(lr.getLeaveType(), lr.getTotalDays(), Integer::sum);
            byMonth.merge(lr.getStartDate().getMonthValue(), lr.getTotalDays(), Integer::sum);

            Long deptId = employeeRepository.findById(lr.getEmployeeId())
                .map(Employee::getDepartmentId)
                .orElse(null);
            int[] bucket = deptApprovedPending.computeIfAbsent(deptId != null ? deptId : 0L, k -> new int[2]);
            if (lr.getStatus() == LeaveRequest.LeaveStatus.APPROVED) {
                bucket[0] += lr.getTotalDays();
            } else {
                bucket[1] += lr.getTotalDays();
            }
            if (deptId != null) {
                deptNameCache.putIfAbsent(deptId, null);
            }
        }

        if (!deptNameCache.isEmpty()) {
            List<Long> deptIds = new ArrayList<>(deptNameCache.keySet());
            departmentRepository.findAllById(deptIds).forEach(d -> deptNameCache.put(d.getId(), d.getName()));
        }

        String[] monthLabels = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

        List<LeaveAnalyticsResponse.LeaveTypeDatum> byTypeData = byType.entrySet().stream()
            .map(e -> LeaveAnalyticsResponse.LeaveTypeDatum.builder()
                .type(e.getKey().name())
                .label(leaveTypeLabel(e.getKey()))
                .days(e.getValue())
                .build())
            .sorted(Comparator.comparing(LeaveAnalyticsResponse.LeaveTypeDatum::getDays).reversed())
            .toList();

        List<LeaveAnalyticsResponse.LeaveMonthDatum> byMonthData = byMonth.entrySet().stream()
            .map(e -> LeaveAnalyticsResponse.LeaveMonthDatum.builder()
                .month(e.getKey())
                .monthLabel(monthLabels[e.getKey() - 1])
                .days(e.getValue())
                .build())
            .sorted(Comparator.comparing(LeaveAnalyticsResponse.LeaveMonthDatum::getMonth))
            .toList();

        List<LeaveAnalyticsResponse.DepartmentLeaveDatum> byDeptData = deptApprovedPending.entrySet().stream()
            .filter(e -> e.getKey() > 0)
            .map(e -> LeaveAnalyticsResponse.DepartmentLeaveDatum.builder()
                .name(deptNameCache.getOrDefault(e.getKey(), "Unknown"))
                .approvedDays(e.getValue()[0])
                .pendingDays(e.getValue()[1])
                .build())
            .sorted(Comparator.comparing(LeaveAnalyticsResponse.DepartmentLeaveDatum::getApprovedDays).reversed())
            .toList();

        return LeaveAnalyticsResponse.builder()
            .byType(byTypeData)
            .byMonth(byMonthData)
            .byDepartment(byDeptData)
            .build();
    }

    // ------------------------------------------------------------------
    // Helpers — Specification
    // ------------------------------------------------------------------

    private jakarta.persistence.criteria.Predicate[] yearAndStatusPredicates(
            jakarta.persistence.criteria.Root<LeaveRequest> root,
            jakarta.persistence.criteria.CriteriaQuery<?> query,
            jakarta.persistence.criteria.CriteriaBuilder cb,
            int year) {
        List<Predicate> predicates = new ArrayList<>();
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);
        predicates.add(cb.between(root.get("startDate"), start, end));
        predicates.add(root.get("status").in(
            LeaveRequest.LeaveStatus.APPROVED, LeaveRequest.LeaveStatus.PENDING));
        return predicates.toArray(new Predicate[0]);
    }

    private org.springframework.data.jpa.domain.Specification<LeaveRequest> byYearAndStatus(int year) {
        return (root, query, cb) -> cb.and(yearAndStatusPredicates(root, query, cb, year));
    }

    // ------------------------------------------------------------------
    // Helpers — Activity mapping
    // ------------------------------------------------------------------

    private List<DashboardActivityItem> toAuditActivityItems(List<AuditLog> logs) {
        return logs.stream().map(al -> DashboardActivityItem.builder()
            .id(al.getId())
            .action(al.getAction() != null ? al.getAction().name() : "ACTION")
            .description(al.getDescription() != null ? al.getDescription() : "")
            .module(al.getModule() != null ? al.getModule() : "System")
            .userName(al.getUserName() != null ? al.getUserName() : "System")
            .timestamp(al.getTimestamp() != null ? al.getTimestamp() : al.getCreatedAt())
            .iconName(iconForAction(al.getAction()))
            .color(colorForAction(al.getAction()))
            .build())
            .toList();
    }

    private List<DashboardActivityItem> toNotificationActivityItems(List<Notification> notifications) {
        return notifications.stream().map(n -> DashboardActivityItem.builder()
            .id(n.getId())
            .action(n.getType() != null ? n.getType().name() : "SYSTEM")
            .description(n.getMessage() != null ? n.getMessage() : "")
            .module("Notification")
            .userName("System")
            .timestamp(n.getSentAt() != null ? n.getSentAt() : n.getCreatedAt())
            .iconName(iconForNotification(n.getType()))
            .color(colorForNotification(n.getType()))
            .build())
            .toList();
    }

    // ------------------------------------------------------------------
    // Helpers — Icon / color hints
    // ------------------------------------------------------------------

    private String iconForAction(AuditLog.AuditAction action) {
        if (action == null) return "activity";
        return switch (action) {
            case CREATE -> "user-plus";
            case UPDATE -> "edit";
            case DELETE -> "trash";
            case APPROVE -> "check-circle";
            case REJECT -> "x-circle";
            case CANCEL -> "ban";
            case LOGIN -> "log-in";
            case LOGOUT -> "log-out";
            case LOGIN_FAILED -> "alert-triangle";
            case PASSWORD_CHANGE, PASSWORD_RESET -> "key";
            case EXPORT, IMPORT -> "download";
            default -> "activity";
        };
    }

    private String colorForAction(AuditLog.AuditAction action) {
        if (action == null) return "muted";
        return switch (action) {
            case APPROVE -> "success";
            case REJECT, CANCEL, DELETE -> "destructive";
            case CREATE, UPDATE -> "primary";
            case LOGIN, LOGOUT, LOGIN_FAILED -> "warning";
            default -> "muted";
        };
    }

    private String iconForNotification(Notification.NotificationType type) {
        if (type == null) return "bell";
        return switch (type) {
            case LEAVE_REQUEST -> "calendar";
            case LEAVE_APPROVED -> "check-circle";
            case LEAVE_REJECTED -> "x-circle";
            case ATTENDANCE_REGULARIZATION, ATTENDANCE_MARKED -> "clock";
            case SYSTEM, POLICY_UPDATE -> "info";
            case ANNOUNCEMENT -> "megaphone";
            case REMINDER, ALERT -> "alert-circle";
            default -> "bell";
        };
    }

    private String colorForNotification(Notification.NotificationType type) {
        if (type == null) return "muted";
        return switch (type) {
            case LEAVE_APPROVED -> "success";
            case LEAVE_REJECTED -> "destructive";
            case REMINDER, ALERT -> "warning";
            default -> "primary";
        };
    }

    // ------------------------------------------------------------------
    // Helpers — Utilities
    // ------------------------------------------------------------------

    private boolean isPresentLike(Attendance.AttendanceStatus status) {
        if (status == null) return false;
        return status == Attendance.AttendanceStatus.PRESENT
            || status == Attendance.AttendanceStatus.LATE
            || status == Attendance.AttendanceStatus.HALF_DAY
            || status == Attendance.AttendanceStatus.WORK_FROM_HOME;
    }

    private double averageWorkingHours(List<Attendance> records) {
        if (records.isEmpty()) return 0.0;
        double sum = 0.0;
        int count = 0;
        for (Attendance a : records) {
            if (a.getWorkingHours() != null) {
                sum += a.getWorkingHours();
                count++;
            }
        }
        return count > 0 ? round2(sum / count) : 0.0;
    }

    private String leaveTypeLabel(LeaveRequest.LeaveType type) {
        if (type == null) return "Unknown";
        return switch (type) {
            case CL -> "Casual Leave";
            case PL -> "Privilege Leave";
            case SL -> "Sick Leave";
            case EL -> "Earned Leave";
            case ML -> "Maternity Leave";
            case LWP -> "Leave Without Pay";
            case RH -> "Restricted Holiday";
            case OPTIONAL -> "Optional Holiday";
        };
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
