package com.thdc.sems.domain.employee.service.impl;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeCreateResponse;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.EmployeeMapper;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.DesignationRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.employee.service.EmployeeService;
import com.thdc.sems.domain.employee.specification.EmployeeSpecification;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.RoleRepository;
import com.thdc.sems.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

/**
 * Implementation of EmployeeService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    // ----------------------------------------------------------------
    // CRUD
    // ----------------------------------------------------------------

    @Override
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeCreateResponse createEmployee(EmployeeCreateRequest request) {
        log.info("Creating new employee with code: {}", request.getEmployeeCode());

        if (employeeRepository.existsByEmployeeCode(request.getEmployeeCode())) {
            throw new DuplicateEntityException("Employee", "employeeCode", request.getEmployeeCode());
        }

        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEntityException("Employee", "email", request.getEmail());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEntityException("User", "email", request.getEmail());
        }

        Employee employee = employeeMapper.toEntity(request);
        employee = employeeRepository.save(employee);

        String tempPassword = provisionUserAccount(employee);

        EmployeeResponse response = resolveNames(employeeMapper.toResponse(employee));
        log.info("Employee created successfully with ID: {}", employee.getId());
        return EmployeeCreateResponse.builder()
            .employee(response)
            .tempPassword(tempPassword)
            .build();
    }

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public EmployeeResponse updateEmployee(Long id, EmployeeCreateRequest request) {
        log.info("Updating employee with ID: {}", id);

        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        if (!employee.getEmployeeCode().equals(request.getEmployeeCode()) &&
            employeeRepository.existsByEmployeeCode(request.getEmployeeCode())) {
            throw new DuplicateEntityException("Employee", "employeeCode", request.getEmployeeCode());
        }

        if (!employee.getEmail().equals(request.getEmail()) &&
            employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEntityException("Employee", "email", request.getEmail());
        }

        employeeMapper.updateEntityFromRequest(request, employee);
        employee = employeeRepository.save(employee);

        log.info("Employee updated successfully with ID: {}", employee.getId());
        return resolveNames(employeeMapper.toResponse(employee));
    }

    @Override
    @Cacheable(value = "employees", key = "#id")
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));
        return resolveNames(employeeMapper.toResponse(employee));
    }

    @Override
    @Cacheable(value = "employees", key = "'code:' + #employeeCode")
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeByCode(String employeeCode) {
        Employee employee = employeeRepository.findByEmployeeCode(employeeCode)
            .orElseThrow(() -> new EntityNotFoundException("Employee", employeeCode));
        return resolveNames(employeeMapper.toResponse(employee));
    }

    // ----------------------------------------------------------------
    // Queries — paging + name resolution
    // ----------------------------------------------------------------

    @Override
    @Cacheable(value = "employees",
               key = "'page:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getAllEmployees(Pageable pageable) {
        Page<Employee> employees = employeeRepository.findByDeletedFalse(pageable);
        return buildPagedResponse(employees);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getFilteredEmployees(
            String search, Long departmentId, Long designationId,
            String status, String employmentType, Long managerId, Pageable pageable) {

        boolean hasFilters = StringUtils.hasText(search)
            || departmentId != null
            || designationId != null
            || StringUtils.hasText(status)
            || StringUtils.hasText(employmentType)
            || managerId != null;

        Page<Employee> employees;
        if (hasFilters) {
            employees = employeeRepository.findAll(
                EmployeeSpecification.withFilters(
                    search, departmentId, designationId, status, employmentType, managerId),
                pageable);
        } else {
            employees = employeeRepository.findByDeletedFalse(pageable);
        }
        return buildPagedResponse(employees);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> searchEmployees(String searchTerm, Pageable pageable) {
        Page<Employee> employees = employeeRepository.searchEmployees(searchTerm, pageable);
        return buildPagedResponse(employees);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getEmployeesByDepartment(Long departmentId, Pageable pageable) {
        Page<Employee> employees = employeeRepository.findByDepartmentIdAndDeletedFalse(departmentId, pageable);
        return buildPagedResponse(employees);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getEmployeesByStatus(String status, Pageable pageable) {
        Employee.EmployeeStatus empStatus;
        try {
            empStatus = Employee.EmployeeStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid employee status: " + status);
        }
        Page<Employee> employees = employeeRepository.findByStatusAndDeletedFalse(empStatus, pageable);
        return buildPagedResponse(employees);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesByManager(Long managerId) {
        List<Employee> employees = employeeRepository.findByReportingManagerIdAndDeletedFalse(managerId);
        List<EmployeeResponse> responses = employeeMapper.toResponseList(employees);
        resolveNames(responses);
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getPotentialManagers() {
        Page<Employee> managers = employeeRepository.findPotentialManagers(Pageable.unpaged());
        List<EmployeeResponse> responses = employeeMapper.toResponseList(managers.getContent());
        resolveNames(responses);
        return responses;
    }

    // ----------------------------------------------------------------
    // Status management
    // ----------------------------------------------------------------

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public void updateStatus(Long id, String status) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        Employee.EmployeeStatus newStatus;
        try {
            newStatus = Employee.EmployeeStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid employee status: " + status);
        }

        Employee.EmployeeStatus current = employee.getStatus();

        // Enforce transition rules
        if (current == Employee.EmployeeStatus.TERMINATED &&
            newStatus != Employee.EmployeeStatus.INACTIVE) {
            throw new BusinessRuleViolationException(
                "Cannot change status from TERMINATED to " + newStatus
                    + ". Terminated employees can only be moved to INACTIVE.");
        }

        employee.setStatus(newStatus);
        employeeRepository.save(employee);
        log.info("Employee ID {} status changed from {} to {}", id, current, newStatus);
    }

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public void deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        employee.setStatus(Employee.EmployeeStatus.INACTIVE);
        employeeRepository.save(employee);
        log.info("Employee deactivated with ID: {}", id);
    }

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public void reactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        employee.setStatus(Employee.EmployeeStatus.ACTIVE);
        employeeRepository.save(employee);
        log.info("Employee reactivated with ID: {}", id);
    }

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public void deleteEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        employee.softDelete("SYSTEM");
        employee.setStatus(Employee.EmployeeStatus.TERMINATED);
        employeeRepository.save(employee);
        log.info("Employee soft deleted with ID: {}", id);
    }

    // ----------------------------------------------------------------
    // Existence checks
    // ----------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmployeeCode(String employeeCode) {
        return employeeRepository.existsByEmployeeCode(employeeCode);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return employeeRepository.existsByEmail(email);
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private PagedResponse<EmployeeResponse> buildPagedResponse(Page<Employee> employees) {
        List<EmployeeResponse> responses = employeeMapper.toResponseList(employees.getContent());
        resolveNames(responses);
        return PagedResponse.of(
            responses,
            employees.getNumber(),
            employees.getSize(),
            employees.getTotalElements()
        );
    }

    /**
     * Populates departmentName, designationName, and reportingManagerName
     * on the response DTO using a simple repository lookup. Null fields are
     * silently skipped so the method is safe to call on any response.
     *
     * @return the same response instance with names resolved
     */
    private EmployeeResponse resolveNames(EmployeeResponse response) {
        if (response == null) return null;
        if (response.getDepartmentId() != null) {
            departmentRepository.findById(response.getDepartmentId())
                .ifPresent(dept -> response.setDepartmentName(dept.getName()));
        }
        if (response.getDesignationId() != null) {
            designationRepository.findById(response.getDesignationId())
                .ifPresent(desg -> response.setDesignationName(desg.getName()));
        }
        if (response.getReportingManagerId() != null) {
            employeeRepository.findById(response.getReportingManagerId())
                .ifPresent(mgr -> response.setReportingManagerName(mgr.getFullName()));
        }
        return response;
    }

    private void resolveNames(List<EmployeeResponse> responses) {
        if (responses != null) {
            responses.forEach(this::resolveNames);
        }
    }

    /**
     * Creates a login account for the newly hired employee. Generates a
     * random temporary password, encodes it, and saves a User record
     * linked to the employee. The plain-text password is returned so the
     * caller can communicate it to the new employee.
     */
    private String provisionUserAccount(Employee employee) {
        Role employeeRole = roleRepository.findByName("EMPLOYEE")
            .orElseThrow(() -> new IllegalStateException("EMPLOYEE role is not configured in the database"));

        String tempPassword = generateTemporaryPassword();

        User user = User.builder()
            .username(employee.getEmail())
            .password(passwordEncoder.encode(tempPassword))
            .email(employee.getEmail())
            .employeeId(employee.getId())
            .mustChangePassword(true)
            .build();
        user.addRole(employeeRole);

        userRepository.save(user);
        log.info("Login account provisioned for employee {} (id={})", employee.getEmail(), employee.getId());
        return tempPassword;
    }

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SPECIAL = "!@#$%^&*";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;

    /**
     * Generates a random 12-character password that satisfies complexity
     * requirements: at least one uppercase, lowercase, digit, and special char.
     */
    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(12);
        sb.append(UPPER.charAt(SECURE_RANDOM.nextInt(UPPER.length())));
        sb.append(LOWER.charAt(SECURE_RANDOM.nextInt(LOWER.length())));
        sb.append(DIGITS.charAt(SECURE_RANDOM.nextInt(DIGITS.length())));
        sb.append(SPECIAL.charAt(SECURE_RANDOM.nextInt(SPECIAL.length())));
        for (int i = 4; i < 12; i++) {
            sb.append(ALL.charAt(SECURE_RANDOM.nextInt(ALL.length())));
        }
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = SECURE_RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }
}
