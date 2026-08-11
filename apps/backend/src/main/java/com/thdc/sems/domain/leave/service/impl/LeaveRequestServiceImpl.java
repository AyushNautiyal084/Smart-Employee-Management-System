package com.thdc.sems.domain.leave.service.impl;

import com.thdc.sems.application.dto.request.LeaveActionRequest;
import com.thdc.sems.application.dto.request.LeaveRequestCreateRequest;
import com.thdc.sems.application.dto.response.LeaveBalanceResponse;
import com.thdc.sems.application.dto.response.LeaveCalendarDay;
import com.thdc.sems.application.dto.response.LeaveRequestResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.common.exception.InsufficientLeaveBalanceException;
import com.thdc.sems.domain.employee.model.Department;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.leave.model.Holiday;
import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.HolidayRepository;
import com.thdc.sems.domain.leave.repository.LeaveBalanceRepository;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
import com.thdc.sems.domain.leave.service.LeaveRequestService;
import com.thdc.sems.domain.notification.model.Notification;
import com.thdc.sems.domain.notification.service.NotificationService;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of LeaveRequestService handling the full leave workflow:
 * apply, approve, reject, cancel, balance, and calendar.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final HolidayRepository holidayRepository;
    private final NotificationService notificationService;

    @Override
    public LeaveRequestResponse createLeaveRequest(LeaveRequestCreateRequest request) {
        Employee currentEmployee = getCurrentEmployee();

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessRuleViolationException("Start date cannot be after end date", "INVALID_LEAVE_DATES");
        }

        List<LeaveRequest> overlapping = leaveRequestRepository.findOverlappingLeaves(
            currentEmployee.getId(), request.getStartDate(), request.getEndDate());
        if (!overlapping.isEmpty()) {
            throw new BusinessRuleViolationException(
                "Leave already applied for the overlapping period " + request.getStartDate() + " to " + request.getEndDate(),
                "LEAVE_OVERLAP");
        }

        int totalDays;
        if (Boolean.TRUE.equals(request.getIsHalfDay())) {
            if (!request.getStartDate().equals(request.getEndDate())) {
                throw new BusinessRuleViolationException(
                    "Half-day leave must be for a single day", "INVALID_HALF_DAY");
            }
            totalDays = 1;
        } else {
            totalDays = countWorkingDays(request.getStartDate(), request.getEndDate());
        }
        if (totalDays <= 0) {
            throw new BusinessRuleViolationException(
                "Selected dates contain only weekends; no working days to apply", "NO_WORKING_DAYS");
        }

        int year = request.getStartDate().getYear();
        LeaveBalance balance = getOrCreateBalance(currentEmployee.getId(), request.getLeaveTypeId(), year);
        if (request.getLeaveTypeId() != LeaveRequest.LeaveType.LWP
            && !balance.hasSufficientBalance(totalDays)) {
            throw new InsufficientLeaveBalanceException(
                request.getLeaveTypeId().name(), totalDays, balance.calculateAvailable());
        }

        Long approverId = resolveApproverId(currentEmployee);
        log.info("Leave approver resolved to employee ID: {}", approverId);

        LeaveRequest leaveRequest = LeaveRequest.builder()
            .employeeId(currentEmployee.getId())
            .leaveTypeId(enumToId(request.getLeaveTypeId()))
            .leaveType(request.getLeaveTypeId())
            .startDate(request.getStartDate())
            .endDate(request.getEndDate())
            .totalDays(totalDays)
            .reason(request.getReason())
            .status(LeaveRequest.LeaveStatus.PENDING)
            .approverId(approverId)
            .isHalfDay(Boolean.TRUE.equals(request.getIsHalfDay()))
            .halfDayType(request.getHalfDayType())
            .contactNumber(request.getContactNumber())
            .addressDuringLeave(request.getAddressDuringLeave())
            .build();
        leaveRequest = leaveRequestRepository.save(leaveRequest);

        balance.setPending(balance.getPending() + totalDays);
        balance.calculateAvailable();
        leaveBalanceRepository.save(balance);

        notifyApprover(leaveRequest, currentEmployee);
        log.info("Leave request created with ID: {}", leaveRequest.getId());
        return toResponse(leaveRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LeaveRequestResponse> getMyLeaves(Pageable pageable) {
        Employee currentEmployee = getCurrentEmployee();
        Page<LeaveRequest> leaves = leaveRequestRepository
            .findByEmployeeIdOrderByCreatedAtDesc(currentEmployee.getId(), pageable);
        List<LeaveRequestResponse> responses = leaves.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return PagedResponse.of(responses, leaves.getNumber(), leaves.getSize(), leaves.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LeaveRequestResponse> getTeamLeaves(Pageable pageable) {
        Employee currentEmployee = getCurrentEmployee();
        List<Employee> team = employeeRepository
            .findByReportingManagerIdAndDeletedFalse(currentEmployee.getId());
        if (team.isEmpty()) {
            return PagedResponse.of(Collections.emptyList(), pageable.getPageNumber(), pageable.getPageSize(), 0);
        }
        List<Long> teamIds = team.stream().map(Employee::getId).collect(Collectors.toList());
        Page<LeaveRequest> leaves = leaveRequestRepository
            .findByEmployeeIdInOrderByCreatedAtDesc(teamIds, pageable);
        List<LeaveRequestResponse> responses = leaves.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return PagedResponse.of(responses, leaves.getNumber(), leaves.getSize(), leaves.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LeaveRequestResponse> getPendingApprovals(Pageable pageable) {
        Employee currentEmployee = getCurrentEmployee();
        User currentUser = getCurrentUser();
        List<LeaveRequest> pending;
        long total;

        if (currentUser.hasRole("ADMIN") || currentUser.hasRole("HR") || currentUser.hasRole("SUPER_ADMIN")) {
            Page<LeaveRequest> page = leaveRequestRepository
                .findByStatusOrderByCreatedAtDesc(LeaveRequest.LeaveStatus.PENDING, pageable);
            pending = page.getContent();
            total = page.getTotalElements();
        } else {
            List<LeaveRequest> all = leaveRequestRepository
                .findByApproverIdAndStatusOrderByCreatedAtAsc(currentEmployee.getId(), LeaveRequest.LeaveStatus.PENDING);
            total = all.size();
            pending = pageSlice(all, pageable);
        }

        List<LeaveRequestResponse> responses = pending.stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return PagedResponse.of(responses, pageable.getPageNumber(), pageable.getPageSize(), total);
    }

    @Override
    public LeaveRequestResponse approveLeave(Long leaveRequestId, LeaveActionRequest request) {
        LeaveRequest leaveRequest = getLeaveRequest(leaveRequestId);
        ensurePending(leaveRequest);
        ensureApprovalAuthority(leaveRequest);

        leaveRequest.setStatus(LeaveRequest.LeaveStatus.APPROVED);
        leaveRequest.setApprovalDate(LocalDate.now());
        leaveRequest.setApprovalRemarks(request.getApprovalRemarks());

        LeaveBalance balance = getOrCreateBalance(leaveRequest.getEmployeeId(), leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear());
        balance.setPending(Math.max(0, balance.getPending() - leaveRequest.getTotalDays()));
        balance.setUsed(balance.getUsed() + leaveRequest.getTotalDays());
        balance.calculateAvailable();
        leaveBalanceRepository.save(balance);

        leaveRequestRepository.save(leaveRequest);
        notifyEmployee(leaveRequest, Notification.NotificationType.LEAVE_APPROVED,
            "Leave Approved",
            "Your " + leaveRequest.getLeaveType() + " leave from " + leaveRequest.getStartDate()
                + " to " + leaveRequest.getEndDate() + " has been approved.");
        log.info("Leave request {} approved", leaveRequestId);
        return toResponse(leaveRequest);
    }

    @Override
    public LeaveRequestResponse rejectLeave(Long leaveRequestId, LeaveActionRequest request) {
        if (!StringUtils.hasText(request.getRejectionReason())) {
            throw new BusinessRuleViolationException("Rejection reason is required", "REJECTION_REASON_REQUIRED");
        }
        LeaveRequest leaveRequest = getLeaveRequest(leaveRequestId);
        ensurePending(leaveRequest);
        ensureApprovalAuthority(leaveRequest);

        leaveRequest.setStatus(LeaveRequest.LeaveStatus.REJECTED);
        leaveRequest.setRejectionReason(request.getRejectionReason());

        LeaveBalance balance = getOrCreateBalance(leaveRequest.getEmployeeId(), leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear());
        balance.setPending(Math.max(0, balance.getPending() - leaveRequest.getTotalDays()));
        balance.calculateAvailable();
        leaveBalanceRepository.save(balance);

        leaveRequestRepository.save(leaveRequest);
        notifyEmployee(leaveRequest, Notification.NotificationType.LEAVE_REJECTED,
            "Leave Rejected",
            "Your " + leaveRequest.getLeaveType() + " leave from " + leaveRequest.getStartDate()
                + " to " + leaveRequest.getEndDate() + " has been rejected."
                + (request.getRejectionReason() != null ? " Reason: " + request.getRejectionReason() : ""));
        log.info("Leave request {} rejected", leaveRequestId);
        return toResponse(leaveRequest);
    }

    @Override
    public LeaveRequestResponse cancelLeave(Long leaveRequestId, String reason) {
        LeaveRequest leaveRequest = getLeaveRequest(leaveRequestId);
        Employee currentEmployee = getCurrentEmployee();
        if (!leaveRequest.getEmployeeId().equals(currentEmployee.getId())) {
            throw new AccessDeniedException("You can only cancel your own leave requests");
        }
        ensurePending(leaveRequest);

        leaveRequest.setStatus(LeaveRequest.LeaveStatus.CANCELLED);
        leaveRequest.setCancelledAt(LocalDate.now());
        leaveRequest.setCancelledBy(currentEmployee.getId());
        leaveRequest.setCancellationReason(reason);

        LeaveBalance balance = getOrCreateBalance(leaveRequest.getEmployeeId(), leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear());
        balance.setPending(Math.max(0, balance.getPending() - leaveRequest.getTotalDays()));
        balance.calculateAvailable();
        leaveBalanceRepository.save(balance);

        leaveRequestRepository.save(leaveRequest);
        log.info("Leave request {} cancelled", leaveRequestId);
        return toResponse(leaveRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getLeaveBalance(Integer year) {
        Employee currentEmployee = getCurrentEmployee();
        int balanceYear = year != null ? year : LocalDate.now().getYear();
        List<LeaveBalance> balances = leaveBalanceRepository
            .findByEmployeeIdAndYear(currentEmployee.getId(), balanceYear);
        if (balances.isEmpty()) {
            balances = createDefaultBalances(currentEmployee.getId(), balanceYear);
        }
        return balances.stream()
            .map(this::toBalanceResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveCalendarDay> getLeaveCalendar(int month, int year) {
        LocalDate firstDay = LocalDate.of(year, month, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());

        Map<LocalDate, Holiday> holidayByDate = holidayRepository
            .findByYearAndActiveTrueOrderByHolidayDateAsc(year)
            .stream()
            .collect(Collectors.toMap(Holiday::getHolidayDate, h -> h));

        List<LeaveRequest> approved = leaveRequestRepository.findApprovedInRange(firstDay, lastDay);
        Map<Long, String> employeeNameCache = new HashMap<>();

        List<LeaveCalendarDay> calendar = new ArrayList<>();
        for (LocalDate date = firstDay; !date.isAfter(lastDay); date = date.plusDays(1)) {
            LocalDate currentDate = date;
            Holiday holiday = holidayByDate.get(currentDate);

            List<LeaveCalendarDay.LeaveCalendarEntry> entries = approved.stream()
                .filter(lr -> !currentDate.isBefore(lr.getStartDate()) && !currentDate.isAfter(lr.getEndDate()))
                .map(lr -> LeaveCalendarDay.LeaveCalendarEntry.builder()
                    .employeeId(lr.getEmployeeId())
                    .employeeName(employeeNameCache.computeIfAbsent(lr.getEmployeeId(), this::resolveEmployeeName))
                    .leaveType(lr.getLeaveType().name())
                    .isHalfDay(Boolean.TRUE.equals(lr.getIsHalfDay()))
                    .build())
                .collect(Collectors.toList());

            calendar.add(LeaveCalendarDay.builder()
                .date(currentDate)
                .isHoliday(holiday != null)
                .holidayName(holiday != null ? holiday.getName() : null)
                .entries(entries)
                .build());
        }
        return calendar;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private User getCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new EntityNotFoundException("User", username));
    }

    private Employee getCurrentEmployee() {
        User user = getCurrentUser();
        Long employeeId = user.getEmployeeId();
        if (employeeId == null) {
            throw new BusinessRuleViolationException(
                "No employee profile is linked to the current account", "EMPLOYEE_NOT_LINKED");
        }
        return employeeRepository.findById(employeeId)
            .orElseThrow(() -> new EntityNotFoundException("Employee", employeeId));
    }

    private LeaveRequest getLeaveRequest(Long id) {
        return leaveRequestRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("LeaveRequest", id));
    }

    private void ensurePending(LeaveRequest leaveRequest) {
        if (leaveRequest.getStatus() != LeaveRequest.LeaveStatus.PENDING) {
            throw new BusinessRuleViolationException(
                "Only pending leave requests can be actioned. Current status: " + leaveRequest.getStatus(),
                "INVALID_LEAVE_STATUS");
        }
    }

    private void ensureApprovalAuthority(LeaveRequest leaveRequest) {
        User currentUser = getCurrentUser();
        boolean isAdminOrHr = currentUser.hasRole("ADMIN") || currentUser.hasRole("HR")
            || currentUser.hasRole("SUPER_ADMIN");
        boolean isApprover = currentUser.getEmployeeId() != null
            && currentUser.getEmployeeId().equals(leaveRequest.getApproverId());
        if (!isAdminOrHr && !isApprover) {
            throw new AccessDeniedException("You are not authorized to approve or reject this leave request");
        }
    }

    private Long resolveApproverId(Employee employee) {
        if (employee.getReportingManagerId() != null) {
            return employee.getReportingManagerId();
        }
        return findAdminOrHrEmployeeId();
    }

    private Long findAdminOrHrEmployeeId() {
        for (String role : new String[]{"HR", "ADMIN"}) {
            Page<User> users = userRepository.findByRoleName(role, Pageable.ofSize(1));
            if (users.hasContent()) {
                User user = users.getContent().get(0);
                if (user.getEmployeeId() != null) {
                    return user.getEmployeeId();
                }
            }
        }
        throw new BusinessRuleViolationException(
            "No approver available. Please configure a reporting manager or an HR/Admin account.",
            "NO_APPROVER");
    }

    private void notifyApprover(LeaveRequest leaveRequest, Employee applicant) {
        if (leaveRequest.getApproverId() == null) {
            return;
        }
        userRepository.findByEmployeeId(leaveRequest.getApproverId()).ifPresent(approverUser ->
            notificationService.createNotification(
                approverUser.getId(),
                leaveRequest.getEmployeeId(),
                "New Leave Request",
                applicant.getFullName() + " has applied for " + leaveRequest.getLeaveType()
                    + " leave from " + leaveRequest.getStartDate() + " to " + leaveRequest.getEndDate()
                    + " (" + leaveRequest.getTotalDays() + " day(s)).",
                Notification.NotificationType.LEAVE_REQUEST,
                "LEAVE_REQUEST",
                leaveRequest.getId(),
                "/leave"));
    }

    private void notifyEmployee(LeaveRequest leaveRequest, Notification.NotificationType type,
                                String title, String message) {
        userRepository.findByEmployeeId(leaveRequest.getEmployeeId()).ifPresent(employeeUser ->
            notificationService.createNotification(
                employeeUser.getId(),
                leaveRequest.getEmployeeId(),
                title,
                message,
                type,
                "LEAVE_REQUEST",
                leaveRequest.getId(),
                "/leave"));
    }

    private LeaveBalance getOrCreateBalance(Long employeeId, LeaveRequest.LeaveType leaveType, Integer year) {
        return leaveBalanceRepository
            .findByEmployeeIdAndLeaveTypeAndYear(employeeId, leaveType, year)
            .orElseGet(() -> {
                LeaveBalance balance = buildDefaultBalance(employeeId, leaveType, year);
                return leaveBalanceRepository.save(balance);
            });
    }

    private List<LeaveBalance> createDefaultBalances(Long employeeId, int year) {
        List<LeaveBalance> balances = new ArrayList<>();
        for (LeaveRequest.LeaveType type : LeaveRequest.LeaveType.values()) {
            balances.add(leaveBalanceRepository.save(buildDefaultBalance(employeeId, type, year)));
        }
        return balances;
    }

    private LeaveBalance buildDefaultBalance(Long employeeId, LeaveRequest.LeaveType leaveType, int year) {
        int opening = switch (leaveType) {
            case CL -> 12;
            case PL -> 12;
            case SL -> 6;
            case RH -> 2;
            default -> 0;
        };
        LeaveBalance balance = LeaveBalance.builder()
            .employeeId(employeeId)
            .leaveTypeId(enumToId(leaveType))
            .leaveType(leaveType)
            .year(year)
            .openingBalance(opening)
            .credited(0)
            .used(0)
            .pending(0)
            .carriedForward(0)
            .encashed(0)
            .lapsed(0)
            .lastUpdated(LocalDate.now())
            .build();
        balance.calculateAvailable();
        return balance;
    }

    private Long enumToId(LeaveRequest.LeaveType leaveType) {
        return (long) (leaveType.ordinal() + 1);
    }

    private int countWorkingDays(LocalDate start, LocalDate end) {
        int days = 0;
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                days++;
            }
            cursor = cursor.plusDays(1);
        }
        return days;
    }

    private String resolveEmployeeName(Long employeeId) {
        return employeeRepository.findById(employeeId)
            .map(Employee::getFullName)
            .orElse("Employee #" + employeeId);
    }

    private <T> List<T> pageSlice(List<T> source, Pageable pageable) {
        if (source.isEmpty()) {
            return Collections.emptyList();
        }
        int from = (int) Math.min((long) pageable.getOffset(), source.size());
        int to = (int) Math.min(from + (long) pageable.getPageSize(), source.size());
        return new ArrayList<>(source.subList(from, to));
    }

    private String resolveDepartmentName(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
            .map(Department::getName)
            .orElse(null);
    }

    // ------------------------------------------------------------------
    // Mapping
    // ------------------------------------------------------------------

    private LeaveRequestResponse toResponse(LeaveRequest leaveRequest) {
        String employeeName = resolveEmployeeName(leaveRequest.getEmployeeId());
        String approverName = leaveRequest.getApproverId() != null
            ? resolveEmployeeName(leaveRequest.getApproverId()) : null;
        Employee employee = employeeRepository.findById(leaveRequest.getEmployeeId()).orElse(null);
        String departmentName = employee != null
            ? resolveDepartmentName(employee.getDepartmentId()) : null;

        return LeaveRequestResponse.builder()
            .id(leaveRequest.getId())
            .employeeId(leaveRequest.getEmployeeId())
            .employeeCode(employee != null ? employee.getEmployeeCode() : null)
            .employeeName(employeeName)
            .departmentName(departmentName)
            .leaveType(leaveRequest.getLeaveType())
            .startDate(leaveRequest.getStartDate())
            .endDate(leaveRequest.getEndDate())
            .totalDays(leaveRequest.getTotalDays())
            .reason(leaveRequest.getReason())
            .status(leaveRequest.getStatus())
            .approverId(leaveRequest.getApproverId())
            .approverName(approverName)
            .approvalDate(leaveRequest.getApprovalDate())
            .approvalRemarks(leaveRequest.getApprovalRemarks())
            .rejectionReason(leaveRequest.getRejectionReason())
            .isHalfDay(Boolean.TRUE.equals(leaveRequest.getIsHalfDay()))
            .halfDayType(leaveRequest.getHalfDayType())
            .contactNumber(leaveRequest.getContactNumber())
            .addressDuringLeave(leaveRequest.getAddressDuringLeave())
            .createdAt(leaveRequest.getCreatedAt() != null ? leaveRequest.getCreatedAt().toString() : null)
            .build();
    }

    private LeaveBalanceResponse toBalanceResponse(LeaveBalance balance) {
        return LeaveBalanceResponse.builder()
            .leaveType(balance.getLeaveType())
            .leaveTypeName(displayName(balance.getLeaveType()))
            .openingBalance(balance.getOpeningBalance())
            .credited(balance.getCredited())
            .used(balance.getUsed())
            .pending(balance.getPending())
            .available(balance.calculateAvailable())
            .carriedForward(balance.getCarriedForward())
            .year(balance.getYear())
            .build();
    }

    private String displayName(LeaveRequest.LeaveType type) {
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
}
