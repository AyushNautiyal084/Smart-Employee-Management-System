package com.thdc.sems.domain.employee.service.impl;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeCreateResponse;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.application.mapper.EmployeeMapper;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.DesignationRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.RoleRepository;
import com.thdc.sems.domain.user.repository.UserRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for EmployeeServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private EmployeeMapper employeeMapper;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DesignationRepository designationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Employee employee;
    private EmployeeCreateRequest createRequest;
    private EmployeeResponse employeeResponse;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
            .id(1L)
            .employeeCode("EMP0001")
            .firstName("John")
            .lastName("Doe")
            .email("john.doe@thdc.co.in")
            .status(Employee.EmployeeStatus.ACTIVE)
            .dateOfJoining(LocalDate.now())
            .gender(Employee.Gender.MALE)
            .build();

        createRequest = EmployeeCreateRequest.builder()
            .employeeCode("EMP0001")
            .firstName("John")
            .lastName("Doe")
            .email("john.doe@thdc.co.in")
            .gender("MALE")
            .dateOfJoining(LocalDate.now())
            .build();

        employeeResponse = EmployeeResponse.builder()
            .id(1L)
            .employeeCode("EMP0001")
            .firstName("John")
            .lastName("Doe")
            .fullName("John Doe")
            .email("john.doe@thdc.co.in")
            .status("ACTIVE")
            .build();
    }

    @Test
    @DisplayName("Should create employee successfully with user provisioning")
    void createEmployee_Success() {
        when(employeeRepository.existsByEmployeeCode(anyString())).thenReturn(false);
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeMapper.toEntity(any(EmployeeCreateRequest.class))).thenReturn(employee);
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);
        when(employeeMapper.toResponse(any(Employee.class))).thenReturn(employeeResponse);

        Role empRole = Role.builder().id(1L).name("EMPLOYEE").build();
        when(roleRepository.findByName("EMPLOYEE")).thenReturn(Optional.of(empRole));
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(User.builder().id(1L).build());

        EmployeeCreateResponse result = employeeService.createEmployee(createRequest);

        assertThat(result).isNotNull();
        assertThat(result.getEmployee()).isNotNull();
        assertThat(result.getEmployee().getEmployeeCode()).isEqualTo("EMP0001");
        assertThat(result.getTempPassword()).isNotNull();
        assertThat(result.getTempPassword()).hasSize(12);
        verify(employeeRepository).save(any(Employee.class));
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw exception when employee code already exists")
    void createEmployee_DuplicateCode() {
        when(employeeRepository.existsByEmployeeCode("EMP0001")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(createRequest))
            .isInstanceOf(DuplicateEntityException.class)
            .hasMessageContaining("Employee already exists with employeeCode: EMP0001");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when email already exists")
    void createEmployee_DuplicateEmail() {
        when(employeeRepository.existsByEmployeeCode(anyString())).thenReturn(false);
        when(employeeRepository.existsByEmail("john.doe@thdc.co.in")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(createRequest))
            .isInstanceOf(DuplicateEntityException.class)
            .hasMessageContaining("Employee already exists with email: john.doe@thdc.co.in");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get employee by ID successfully")
    void getEmployeeById_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(any(Employee.class))).thenReturn(employeeResponse);

        EmployeeResponse result = employeeService.getEmployeeById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw exception when employee not found by ID")
    void getEmployeeById_NotFound() {
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(999L))
            .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("Should return paged list of non-deleted employees")
    void getAllEmployees_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        List<Employee> employees = List.of(employee);
        Page<Employee> employeePage = new PageImpl<>(employees, pageable, 1);

        when(employeeRepository.findByDeletedFalse(pageable)).thenReturn(employeePage);
        when(employeeMapper.toResponseList(any())).thenReturn(List.of(employeeResponse));

        var result = employeeService.getAllEmployees(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should update employee successfully")
    void updateEmployee_Success() {
        Employee existingEmployee = Employee.builder()
            .id(1L)
            .employeeCode("EMP0001")
            .email("old.email@thdc.co.in")
            .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existingEmployee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);
        when(employeeMapper.toResponse(any(Employee.class))).thenReturn(employeeResponse);

        EmployeeResponse result = employeeService.updateEmployee(1L, createRequest);

        assertThat(result).isNotNull();
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should delete employee (soft delete) successfully")
    void deleteEmployee_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        employeeService.deleteEmployee(1L);

        verify(employeeRepository).save(any(Employee.class));
        assertThat(employee.getDeleted()).isTrue();
    }

    @Test
    @DisplayName("Should update employee status successfully")
    void updateStatus_Success() {
        Employee existingEmployee = Employee.builder()
            .id(1L)
            .employeeCode("EMP0001")
            .status(Employee.EmployeeStatus.ACTIVE)
            .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existingEmployee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(existingEmployee);

        employeeService.updateStatus(1L, "INACTIVE");

        assertThat(existingEmployee.getStatus()).isEqualTo(Employee.EmployeeStatus.INACTIVE);
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException for invalid status")
    void updateStatus_InvalidStatus() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> employeeService.updateStatus(1L, "INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid employee status");
    }

    @Test
    @DisplayName("Should check employee code existence")
    void existsByEmployeeCode_True() {
        when(employeeRepository.existsByEmployeeCode("EMP0001")).thenReturn(true);

        boolean exists = employeeService.existsByEmployeeCode("EMP0001");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when employee code does not exist")
    void existsByEmployeeCode_False() {
        when(employeeRepository.existsByEmployeeCode("EMP9999")).thenReturn(false);

        boolean exists = employeeService.existsByEmployeeCode("EMP9999");

        assertThat(exists).isFalse();
    }
}
