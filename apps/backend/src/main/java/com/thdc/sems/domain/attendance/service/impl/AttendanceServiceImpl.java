package com.thdc.sems.domain.attendance.service.impl;

import com.thdc.sems.application.dto.request.AttendanceCreateRequest;
import com.thdc.sems.application.dto.response.AttendanceAnalyticsResponse;
import com.thdc.sems.application.dto.response.AttendanceResponse;
import com.thdc.sems.application.dto.response.AttendanceSummaryResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.AttendanceMapper;
import com.thdc.sems.domain.attendance.model.Attendance;
import com.thdc.sems.domain.attendance.repository.AttendanceRepository;
import com.thdc.sems.domain.attendance.service.AttendanceService;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.security.AttendanceScopeResolver;
import com.thdc.sems.domain.employee.model.Department;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Implementation of AttendanceService for attendance tracking and analytics.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceServiceImpl implements AttendanceService {

    private static final LocalTime DEFAULT_SHIFT_START = LocalTime.of(9, 0);

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceMapper attendanceMapper;
    private final AttendanceScopeResolver scopeResolver;

    // ------------------------------------------------------------------
    // Paginated list
    // ------------------------------------------------------------------

    @Override
    public PagedResponse<AttendanceResponse> getAttendances(
            int page, int size, LocalDate date, String status, CustomUserDetails principal) {

        AttendanceScopeResolver.Scope scope = scopeResolver.resolve(principal);
        Specification<Attendance> spec = buildSpecification(date, status, scope);
        Pageable pageable = PageRequest.of(page, Math.min(size, 100),
            Sort.by(Sort.Direction.DESC, "attendanceDate"));

        var attendancePage = attendanceRepository.findAll(spec, pageable);
        List<AttendanceResponse> responses = toResponses(attendancePage.getContent());
        return PagedResponse.of(responses, page, size, attendancePage.getTotalElements());
    }

    // ------------------------------------------------------------------
    // Check-in / check-out
    // ------------------------------------------------------------------

    @Override
    @Transactional
    public AttendanceResponse createAttendance(AttendanceCreateRequest request,
                                               CustomUserDetails principal) {
        Long employeeId = resolveEmployeeId(request, principal);
        LocalDate today = LocalDate.now();

        // Update existing record for today (checkout flow) or create new
        Attendance attendance = attendanceRepository
            .findByEmployeeIdAndAttendanceDate(employeeId, today)
            .orElse(null);

        if (attendance == null) {
            attendance = Attendance.builder()
                .employeeId(employeeId)
                .attendanceDate(today)
                .checkInTime(request.getCheckInTime() != null
                    ? request.getCheckInTime() : LocalTime.now())
                .checkInMethod("MANUAL")
                .status(resolveStatus(request))
                .isLate(resolveLate(request))
                .lateMinutes(resolveLateMinutes(request))
                .remarks(request.getRemarks())
                .build();
        } else {
            // Update existing record - allow check-in time correction
            if (request.getCheckInTime() != null) {
                attendance.setCheckInTime(request.getCheckInTime());
                attendance.setCheckInMethod("MANUAL");
                // Recalculate late status based on new check-in time
                attendance.setIsLate(resolveLateForTime(request.getCheckInTime()));
                attendance.setLateMinutes(resolveLateMinutesForTime(request.getCheckInTime()));
                // Auto-update status to LATE if check-in is late and no explicit status provided
                if (request.getStatus() == null || request.getStatus().isBlank()) {
                    if (resolveLateForTime(request.getCheckInTime())) {
                        attendance.setStatus(Attendance.AttendanceStatus.LATE);
                    } else {
                        attendance.setStatus(Attendance.AttendanceStatus.PRESENT);
                    }
                }
            }
            if (request.getStatus() != null && !request.getStatus().isBlank()) {
                try {
                    attendance.setStatus(Attendance.AttendanceStatus.valueOf(request.getStatus().trim().toUpperCase()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (request.getRemarks() != null) {
                attendance.setRemarks(request.getRemarks());
            }
        }

        if (request.getCheckOutTime() != null) {
            attendance.setCheckOutTime(request.getCheckOutTime());
            attendance.setCheckOutMethod("MANUAL");
        }

        attendance.calculateWorkingHours();
        Attendance saved = attendanceRepository.save(attendance);
        log.debug("Attendance {} for employee {} on {}", saved.getId(), employeeId, today);
        return toResponse(saved);
    }

    private boolean resolveLateForTime(LocalTime checkInTime) {
        return checkInTime != null && checkInTime.isAfter(DEFAULT_SHIFT_START);
    }

    private Integer resolveLateMinutesForTime(LocalTime checkInTime) {
        if (checkInTime != null && checkInTime.isAfter(DEFAULT_SHIFT_START)) {
            return (int) Duration.between(DEFAULT_SHIFT_START, checkInTime).toMinutes();
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Personal summary
    // ------------------------------------------------------------------

    @Override
    public AttendanceSummaryResponse getMySummary(LocalDate from, LocalDate to,
                                                   CustomUserDetails principal) {
        Long employeeId = principal != null ? principal.getEmployeeId() : null;
        if (employeeId == null) {
            return emptySummary();
        }
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.withDayOfMonth(1);

        long totalDays = attendanceRepository.countByEmployeeIdAndAttendanceDateBetween(
            employeeId, start, end);
        long present = countStatus(employeeId, Attendance.AttendanceStatus.PRESENT, start, end);
        long late   = countStatus(employeeId, Attendance.AttendanceStatus.LATE, start, end);
        long half   = countStatus(employeeId, Attendance.AttendanceStatus.HALF_DAY, start, end);
        long leave  = countStatus(employeeId, Attendance.AttendanceStatus.ON_LEAVE, start, end);
        long wfh    = countStatus(employeeId, Attendance.AttendanceStatus.WORK_FROM_HOME, start, end);
        long absent = countStatus(employeeId, Attendance.AttendanceStatus.ABSENT, start, end);

        Double hours = attendanceRepository.calculateTotalWorkingHours(employeeId, start, end);
        double rate = totalDays > 0
            ? Math.round((present + late + half + wfh) * 1000.0 / totalDays) / 10.0 : 0.0;

        return AttendanceSummaryResponse.builder()
            .totalDays(totalDays)
            .presentDays(present)
            .absentDays(absent)
            .lateDays(late)
            .halfDays(half)
            .leaveDays(leave)
            .workFromHomeDays(wfh)
            .totalWorkingHours(hours != null ? BigDecimal.valueOf(hours) : BigDecimal.ZERO)
            .attendanceRate(rate)
            .build();
    }

    // ------------------------------------------------------------------
    // Analytics
    // ------------------------------------------------------------------

    @Override
    public AttendanceAnalyticsResponse getAnalytics(LocalDate from, LocalDate to,
                                                     CustomUserDetails principal) {
        LocalDate end   = to   != null ? to   : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);

        AttendanceScopeResolver.Scope scope = scopeResolver.resolve(principal);
        List<Attendance> records;

        if (scope.getType() == AttendanceScopeResolver.ScopeType.ORG) {
            records = attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(start, end);
        } else if (scope.getType() == AttendanceScopeResolver.ScopeType.TEAM) {
            records = scope.getTeamEmployeeIds().isEmpty() ? List.of()
                : attendanceRepository.findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                    scope.getTeamEmployeeIds(), start, end);
        } else {
            records = scope.getSelfEmployeeId() == null ? List.of()
                : attendanceRepository.findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                    List.of(scope.getSelfEmployeeId()), start, end);
        }

        return buildAnalytics(start, end, records);
    }

    // ------------------------------------------------------------------
    // Private helpers — Specification
    // ------------------------------------------------------------------

    private Specification<Attendance> buildSpecification(
            LocalDate date, String status, AttendanceScopeResolver.Scope scope) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (date != null) {
                predicates.add(cb.equal(root.get("attendanceDate"), date));
            }
            if (status != null && !status.isBlank()) {
                try {
                    predicates.add(cb.equal(root.get("status"),
                        Attendance.AttendanceStatus.valueOf(status.trim().toUpperCase())));
                } catch (IllegalArgumentException ignored) {
                    // invalid status → no filter
                }
            }

            // Scope filter
            if (scope.getType() == AttendanceScopeResolver.ScopeType.TEAM) {
                List<Long> ids = scope.getTeamEmployeeIds();
                predicates.add(root.get("employeeId").in(ids.isEmpty() ? List.of(-1L) : ids));
            } else if (scope.getType() == AttendanceScopeResolver.ScopeType.SELF) {
                Long selfId = scope.getSelfEmployeeId();
                predicates.add(root.get("employeeId").in(
                    selfId != null ? List.of(selfId) : List.of(-1L)));
            }
            // ORG → no employeeId filter

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // ------------------------------------------------------------------
    // Private helpers — Employee ID resolution
    // ------------------------------------------------------------------

    private Long resolveEmployeeId(AttendanceCreateRequest request, CustomUserDetails principal) {
        boolean canManage = principal.hasRole("ADMIN") || principal.hasRole("HR")
            || principal.hasRole("SUPER_ADMIN") || principal.hasRole("MANAGER");

        Long employeeId = request.getEmployeeId();
        if (employeeId != null && !canManage) {
            // Non-privileged users can only record their own attendance
            employeeId = principal.getEmployeeId();
        }
        if (employeeId == null) {
            employeeId = principal.getEmployeeId();
        }
        if (employeeId == null) {
            throw new BusinessRuleViolationException(
                "No employee profile is linked to the current account", "EMPLOYEE_NOT_LINKED");
        }
        return employeeId;
    }

    // ------------------------------------------------------------------
    // Private helpers — Status / late helpers
    // ------------------------------------------------------------------

    private Attendance.AttendanceStatus resolveStatus(AttendanceCreateRequest request) {
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            try {
                return Attendance.AttendanceStatus.valueOf(request.getStatus().trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // fall through
            }
        }
        // Auto-detect LATE status based on check-in time
        LocalTime in = request.getCheckInTime();
        if (in != null && in.isAfter(DEFAULT_SHIFT_START)) {
            return Attendance.AttendanceStatus.LATE;
        }
        return Attendance.AttendanceStatus.PRESENT;
    }

    private boolean resolveLate(AttendanceCreateRequest request) {
        if (request.getLateMinutes() != null && request.getLateMinutes() > 0) return true;
        if (request.isLate()) return true;
        LocalTime in = request.getCheckInTime();
        return in != null && in.isAfter(DEFAULT_SHIFT_START);
    }

    private Integer resolveLateMinutes(AttendanceCreateRequest request) {
        if (request.getLateMinutes() != null) return request.getLateMinutes();
        LocalTime in = request.getCheckInTime();
        if (in != null && in.isAfter(DEFAULT_SHIFT_START)) {
            return (int) Duration.between(DEFAULT_SHIFT_START, in).toMinutes();
        }
        return null;
    }

    private long countStatus(Long employeeId, Attendance.AttendanceStatus status,
                              LocalDate start, LocalDate end) {
        return attendanceRepository.countByEmployeeIdAndStatusAndAttendanceDateBetween(
            employeeId, status, start, end);
    }

    private AttendanceSummaryResponse emptySummary() {
        return AttendanceSummaryResponse.builder()
            .totalWorkingHours(BigDecimal.ZERO)
            .build();
    }

    // ------------------------------------------------------------------
    // Private helpers — Response mapping
    // ------------------------------------------------------------------

    private List<AttendanceResponse> toResponses(List<Attendance> records) {
        if (records.isEmpty()) return List.of();

        List<Long> employeeIds = records.stream()
            .map(Attendance::getEmployeeId).distinct().toList();

        Map<Long, Employee> employees = employeeRepository.findAllById(employeeIds)
            .stream().collect(Collectors.toMap(Employee::getId, e -> e));

        List<Long> departmentIds = employees.values().stream()
            .map(Employee::getDepartmentId).filter(Objects::nonNull).distinct().toList();

        Map<Long, String> departments = departmentIds.isEmpty() ? Map.of()
            : departmentRepository.findAllById(departmentIds).stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));

        return records.stream().map(a -> {
            Employee emp = employees.get(a.getEmployeeId());
            String name     = emp != null ? emp.getFullName() : "Unknown";
            String code     = emp != null ? emp.getEmployeeCode() : null;
            String deptName = emp != null && emp.getDepartmentId() != null
                ? departments.get(emp.getDepartmentId()) : null;
            return attendanceMapper.toResponse(a, name, deptName, code);
        }).toList();
    }

    private AttendanceResponse toResponse(Attendance attendance) {
        Employee emp = employeeRepository.findById(attendance.getEmployeeId()).orElse(null);
        String name     = emp != null ? emp.getFullName() : "Unknown";
        String code     = emp != null ? emp.getEmployeeCode() : null;
        String deptName = emp != null && emp.getDepartmentId() != null
            ? departmentRepository.findById(emp.getDepartmentId())
                .map(Department::getName).orElse(null) : null;
        return attendanceMapper.toResponse(attendance, name, deptName, code);
    }

    // ------------------------------------------------------------------
    // Private helpers — Analytics builder
    // ------------------------------------------------------------------

    private AttendanceAnalyticsResponse buildAnalytics(
            LocalDate start, LocalDate end, List<Attendance> records) {

        Map<LocalDate, AttendanceAnalyticsResponse.DailyDatum> byDate = new LinkedHashMap<>();
        LocalDate d = start;
        while (!d.isAfter(end)) {
            byDate.put(d, AttendanceAnalyticsResponse.DailyDatum.builder().date(d).build());
            d = d.plusDays(1);
        }

        long[] counts = new long[6]; // PRESENT, ABSENT, LATE, HALF_DAY, ON_LEAVE, WORK_FROM_HOME
        double totalHours = 0.0;

        for (Attendance a : records) {
            AttendanceAnalyticsResponse.DailyDatum datum = byDate.computeIfAbsent(
                a.getAttendanceDate(),
                date -> AttendanceAnalyticsResponse.DailyDatum.builder().date(date).build());

            Attendance.AttendanceStatus s = a.getStatus();
            if (s == null) continue;

            switch (s) {
                case PRESENT        -> { datum.setPresent(datum.getPresent() + 1);         counts[0]++; }
                case ABSENT         -> { datum.setAbsent(datum.getAbsent() + 1);           counts[1]++; }
                case LATE           -> { datum.setLate(datum.getLate() + 1);               counts[2]++; }
                case HALF_DAY       -> { datum.setHalfDay(datum.getHalfDay() + 1);         counts[3]++; }
                case ON_LEAVE       -> { datum.setOnLeave(datum.getOnLeave() + 1);         counts[4]++; }
                case WORK_FROM_HOME -> { datum.setWorkFromHome(datum.getWorkFromHome() + 1); counts[5]++; }
                default -> { }
            }

            if (a.getWorkingHours() != null) {
                totalHours += a.getWorkingHours();
            }
        }

        long totalRecords = records.size();
        long presentLike = counts[0] + counts[2] + counts[3] + counts[5];
        double attendanceRate = totalRecords > 0
            ? Math.round(presentLike * 1000.0 / totalRecords) / 10.0 : 0.0;

        List<AttendanceAnalyticsResponse.StatusCount> byStatus = List.of(
            new AttendanceAnalyticsResponse.StatusCount("PRESENT",         counts[0]),
            new AttendanceAnalyticsResponse.StatusCount("ABSENT",          counts[1]),
            new AttendanceAnalyticsResponse.StatusCount("LATE",            counts[2]),
            new AttendanceAnalyticsResponse.StatusCount("HALF_DAY",        counts[3]),
            new AttendanceAnalyticsResponse.StatusCount("ON_LEAVE",        counts[4]),
            new AttendanceAnalyticsResponse.StatusCount("WORK_FROM_HOME",  counts[5])
        );

        return AttendanceAnalyticsResponse.builder()
            .from(start)
            .to(end)
            .daily(new ArrayList<>(byDate.values()))
            .summary(AttendanceAnalyticsResponse.StatusSummary.builder()
                .totalRecords(totalRecords)
                .present(counts[0])
                .absent(counts[1])
                .late(counts[2])
                .halfDay(counts[3])
                .onLeave(counts[4])
                .workFromHome(counts[5])
                .attendanceRate(attendanceRate)
                .totalWorkingHours(BigDecimal.valueOf(Math.round(totalHours * 100.0) / 100.0))
                .build())
            .byStatus(byStatus)
            .build();
    }
}
