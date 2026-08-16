package com.thdc.sems.domain.leave.service.impl;

import com.thdc.sems.application.dto.request.LeaveActionRequest;
import com.thdc.sems.application.dto.request.LeaveRequestCreateRequest;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.common.exception.InsufficientLeaveBalanceException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.HolidayRepository;
import com.thdc.sems.domain.leave.repository.LeaveBalanceRepository;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
import com.thdc.sems.domain.notification.service.NotificationService;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Unit tests for LeaveRequestServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class LeaveRequestServiceImplTest {

    @Mock private LeaveRequestRepository leaveRequestRepository;
    @Mock private LeaveBalanceRepository leaveBalanceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private HolidayRepository holidayRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks private LeaveRequestServiceImpl leaveRequestService;

    private Employee testEmployee;
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("employee1")
                .employeeId(10L)
                .roles(new HashSet<>())
                .build();

        testEmployee = Employee.builder()
                .id(10L)
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .email("john@thdc.co.in")
                .departmentId(5L)
                .reportingManagerId(20L)
                .build();

        // Set security context
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken("employee1", "password"));
        SecurityContextHolder.setContext(context);

        lenient().when(userRepository.findByUsername("employee1")).thenReturn(Optional.of(testUser));
        lenient().when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        lenient().when(employeeRepository.findById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            Employee e = Employee.builder().id(id).firstName("Emp").lastName(String.valueOf(id)).build();
            return Optional.of(e);
        });
    }

    // ---- createLeaveRequest ----

    @Test
    @DisplayName("Create leave request — success with sufficient balance")
    void createLeaveRequest_success() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 9, 3))
                .reason("Vacation")
                .isHalfDay(false)
                .build();

        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(10L)
                .leaveTypeId(1L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .year(2026)
                .openingBalance(12)
                .used(2)
                .pending(0)
                .build();
        balance.calculateAvailable();

        when(leaveRequestRepository.findOverlappingLeaves(eq(10L), any(), any())).thenReturn(Collections.emptyList());
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(10L, LeaveRequest.LeaveType.CL, 2026))
                .thenReturn(Optional.of(balance));

        // Mock manager user lookup for approver
        User managerUser = User.builder()
                .id(3L).username("manager").employeeId(20L)
                .roles(Set.of(Role.builder().name("MANAGER").permissions(new HashSet<>()).build()))
                .build();
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(managerUser));

        LeaveRequest saved = LeaveRequest.builder()
                .id(1L).employeeId(10L).status(LeaveRequest.LeaveStatus.PENDING)
                .startDate(LocalDate.of(2026, 9, 1)).endDate(LocalDate.of(2026, 9, 3))
                .totalDays(3).leaveType(LeaveRequest.LeaveType.CL)
                .approverId(20L)
                .build();
        when(leaveRequestRepository.save(any())).thenReturn(saved);

        leaveRequestService.createLeaveRequest(request);

        ArgumentCaptor<LeaveRequest> captor = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(leaveRequestRepository).save(captor.capture());

        LeaveRequest created = captor.getValue();
        assertThat(created.getStatus()).isEqualTo(LeaveRequest.LeaveStatus.PENDING);
        assertThat(created.getTotalDays()).isEqualTo(3);
        assertThat(created.getApproverId()).isEqualTo(20L);
        assertThat(balance.getPending()).isEqualTo(3);
    }

    @Test
    @DisplayName("Create leave request — start date after end date throws")
    void createLeaveRequest_invalidDates() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 10))
                .endDate(LocalDate.of(2026, 9, 1))
                .isHalfDay(false)
                .build();

        assertThatThrownBy(() -> leaveRequestService.createLeaveRequest(request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Start date cannot be after end date");
    }

    @Test
    @DisplayName("Create leave request — overlapping period throws")
    void createLeaveRequest_overlap() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 9, 3))
                .isHalfDay(false)
                .build();

        LeaveRequest existing = LeaveRequest.builder().id(1L).build();
        when(leaveRequestRepository.findOverlappingLeaves(eq(10L), any(), any()))
                .thenReturn(List.of(existing));

        assertThatThrownBy(() -> leaveRequestService.createLeaveRequest(request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("overlapping period");
    }

    @Test
    @DisplayName("Create leave request — insufficient balance throws")
    void createLeaveRequest_insufficientBalance() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 9, 20))
                .isHalfDay(false)
                .build();

        // Only 5 days available (12 - 7 used)
        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(10L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .year(2026)
                .openingBalance(12)
                .used(7)
                .pending(0)
                .build();
        balance.calculateAvailable();

        when(leaveRequestRepository.findOverlappingLeaves(eq(10L), any(), any())).thenReturn(Collections.emptyList());
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(10L, LeaveRequest.LeaveType.CL, 2026))
                .thenReturn(Optional.of(balance));

        assertThatThrownBy(() -> leaveRequestService.createLeaveRequest(request))
                .isInstanceOf(InsufficientLeaveBalanceException.class);
    }

    @Test
    @DisplayName("Create leave request — half-day must be single day")
    void createLeaveRequest_halfDayMultiDay() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 9, 2))
                .isHalfDay(true)
                .build();

        assertThatThrownBy(() -> leaveRequestService.createLeaveRequest(request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Half-day leave must be for a single day");
    }

    @Test
    @DisplayName("Create leave request — no working days throws")
    void createLeaveRequest_noWorkingDays() {
        LeaveRequestCreateRequest request = LeaveRequestCreateRequest.builder()
                .leaveTypeId(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 5))  // Saturday
                .endDate(LocalDate.of(2026, 9, 6))     // Sunday
                .isHalfDay(false)
                .build();

        when(leaveRequestRepository.findOverlappingLeaves(eq(10L), any(), any())).thenReturn(Collections.emptyList());

        assertThatThrownBy(() -> leaveRequestService.createLeaveRequest(request))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("no working days");
    }

    // ---- approveLeave ----

    @Test
    @DisplayName("Approve leave — updates status, adjusts balance, notifies employee")
    void approveLeave_success() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L)
                .employeeId(10L)
                .leaveType(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 9, 3))
                .totalDays(3)
                .status(LeaveRequest.LeaveStatus.PENDING)
                .approverId(20L)
                .build();

        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        // Set current user as ADMIN to pass approval authority check
        User adminUser = User.builder()
                .id(2L).username("admin").employeeId(20L)
                .roles(Set.of(Role.builder().name("ADMIN").permissions(new HashSet<>()).build()))
                .build();
        when(userRepository.findByUsername("employee1")).thenReturn(Optional.of(adminUser));

        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(10L).leaveTypeId(1L).leaveType(LeaveRequest.LeaveType.CL).year(2026)
                .openingBalance(12).used(2).pending(3).build();
        balance.calculateAvailable();

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(10L, LeaveRequest.LeaveType.CL, 2026))
                .thenReturn(Optional.of(balance));
        when(employeeRepository.findById(20L)).thenReturn(Optional.of(
                Employee.builder().id(20L).firstName("Manager").build()));

        LeaveActionRequest action = LeaveActionRequest.builder().approvalRemarks("Approved").build();
        leaveRequestService.approveLeave(1L, action);

        assertThat(leaveRequest.getStatus()).isEqualTo(LeaveRequest.LeaveStatus.APPROVED);
        assertThat(leaveRequest.getApprovalRemarks()).isEqualTo("Approved");
        assertThat(balance.getPending()).isZero();
        assertThat(balance.getUsed()).isEqualTo(5);

        verify(notificationService).createNotification(anyLong(), eq(10L), eq("Leave Approved"), anyString(), any(), anyString(), anyLong(), anyString());
    }

    // ---- rejectLeave ----

    @Test
    @DisplayName("Reject leave — reason required")
    void rejectLeave_noReason() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L).employeeId(10L).status(LeaveRequest.LeaveStatus.PENDING).approverId(20L).build();
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        User adminUser = User.builder()
                .id(2L).username("admin").employeeId(20L)
                .roles(Set.of(Role.builder().name("ADMIN").permissions(new HashSet<>()).build()))
                .build();
        when(userRepository.findByUsername("employee1")).thenReturn(Optional.of(adminUser));

        LeaveActionRequest action = LeaveActionRequest.builder().build(); // no rejection reason

        assertThatThrownBy(() -> leaveRequestService.rejectLeave(1L, action))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Rejection reason is required");
    }

    @Test
    @DisplayName("Reject leave — success")
    void rejectLeave_success() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L).employeeId(10L).leaveType(LeaveRequest.LeaveType.CL)
                .startDate(LocalDate.of(2026, 9, 1)).endDate(LocalDate.of(2026, 9, 3))
                .totalDays(3).status(LeaveRequest.LeaveStatus.PENDING).approverId(20L)
                .build();
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        User adminUser = User.builder()
                .id(2L).username("admin").employeeId(20L)
                .roles(Set.of(Role.builder().name("HR").permissions(new HashSet<>()).build()))
                .build();
        when(userRepository.findByUsername("employee1")).thenReturn(Optional.of(adminUser));

        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(10L).leaveTypeId(1L).leaveType(LeaveRequest.LeaveType.CL).year(2026)
                .openingBalance(12).used(0).pending(3).build();
        balance.calculateAvailable();

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(10L, LeaveRequest.LeaveType.CL, 2026))
                .thenReturn(Optional.of(balance));
        when(employeeRepository.findById(20L)).thenReturn(Optional.of(
                Employee.builder().id(20L).firstName("HR").build()));

        LeaveActionRequest action = LeaveActionRequest.builder().rejectionReason("Not enough coverage").build();
        leaveRequestService.rejectLeave(1L, action);

        assertThat(leaveRequest.getStatus()).isEqualTo(LeaveRequest.LeaveStatus.REJECTED);
        assertThat(leaveRequest.getRejectionReason()).isEqualTo("Not enough coverage");
        assertThat(balance.getPending()).isZero();
    }

    // ---- cancelLeave ----

    @Test
    @DisplayName("Cancel leave — own request, pending")
    void cancelLeave_success() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L).employeeId(10L).status(LeaveRequest.LeaveStatus.PENDING)
                .leaveType(LeaveRequest.LeaveType.CL).totalDays(2)
                .startDate(LocalDate.of(2026, 9, 1))
                .build();
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(10L).leaveTypeId(1L).leaveType(LeaveRequest.LeaveType.CL).year(2026)
                .openingBalance(12).used(0).pending(2).build();
        balance.calculateAvailable();

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(10L, LeaveRequest.LeaveType.CL, 2026))
                .thenReturn(Optional.of(balance));

        leaveRequestService.cancelLeave(1L, "Change of plans");

        assertThat(leaveRequest.getStatus()).isEqualTo(LeaveRequest.LeaveStatus.CANCELLED);
        assertThat(leaveRequest.getCancellationReason()).isEqualTo("Change of plans");
        assertThat(leaveRequest.getCancelledBy()).isEqualTo(10L);
        assertThat(balance.getPending()).isZero();
    }

    @Test
    @DisplayName("Cancel leave — different user throws AccessDeniedException")
    void cancelLeave_notOwner() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L).employeeId(99L).status(LeaveRequest.LeaveStatus.PENDING) // different employee
                .build();
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        assertThatThrownBy(() -> leaveRequestService.cancelLeave(1L, "reason"))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("only cancel your own");
    }

    @Test
    @DisplayName("Cancel leave — non-pending status throws")
    void cancelLeave_notPending() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(1L).employeeId(10L).status(LeaveRequest.LeaveStatus.APPROVED)
                .build();
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(leaveRequest));

        assertThatThrownBy(() -> leaveRequestService.cancelLeave(1L, "reason"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("INVALID_LEAVE_STATUS");
    }

    // ---- getLeaveRequest (not found) ----

    @Test
    @DisplayName("Leave request not found throws EntityNotFoundException")
    void getLeaveRequest_notFound() {
        assertThatThrownBy(() -> leaveRequestService.approveLeave(999L, new LeaveActionRequest()))
                .isInstanceOf(EntityNotFoundException.class);
    }
}


