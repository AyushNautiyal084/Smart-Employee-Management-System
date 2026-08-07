package com.thdc.sems.domain.employee.service.impl;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.EmployeeMapper;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

    @Override
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeResponse createEmployee(EmployeeCreateRequest request) {
        log.info("Creating new employee with code: {}", request.getEmployeeCode());

        // Validate uniqueness
        if (employeeRepository.existsByEmployeeCode(request.getEmployeeCode())) {
            throw new DuplicateEntityException("Employee", "employeeCode", request.getEmployeeCode());
        }

        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEntityException("Employee", "email", request.getEmail());
        }

        Employee employee = employeeMapper.toEntity(request);
        employee = employeeRepository.save(employee);

        log.info("Employee created successfully with ID: {}", employee.getId());
        return employeeMapper.toResponse(employee);
    }

    @Override
    @CacheEvict(value = "employees", key = "#id")
    public EmployeeResponse updateEmployee(Long id, EmployeeCreateRequest request) {
        log.info("Updating employee with ID: {}", id);

        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));

        // Check uniqueness for fields if changed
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
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Cacheable(value = "employees", key = "#id")
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Employee", id));
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Cacheable(value = "employees", key = "'code:' + #employeeCode")
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeByCode(String employeeCode) {
        Employee employee = employeeRepository.findByEmployeeCode(employeeCode)
            .orElseThrow(() -> new EntityNotFoundException("Employee", employeeCode));
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Cacheable(value = "employees", key = "'page:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getAllEmployees(Pageable pageable) {
        Page<Employee> employees = employeeRepository.findAll(pageable);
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
        Employee.EmployeeStatus empStatus = Employee.EmployeeStatus.valueOf(status.toUpperCase());
        Page<Employee> employees = employeeRepository.findByStatusAndDeletedFalse(empStatus, pageable);
        return buildPagedResponse(employees);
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

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesByManager(Long managerId) {
        List<Employee> employees = employeeRepository.findByReportingManagerIdAndDeletedFalse(managerId);
        return employeeMapper.toResponseList(employees);
    }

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

    private PagedResponse<EmployeeResponse> buildPagedResponse(Page<Employee> employees) {
        List<EmployeeResponse> responses = employeeMapper.toResponseList(employees.getContent());
        return PagedResponse.of(
            responses,
            employees.getNumber(),
            employees.getSize(),
            employees.getTotalElements()
        );
    }
}
