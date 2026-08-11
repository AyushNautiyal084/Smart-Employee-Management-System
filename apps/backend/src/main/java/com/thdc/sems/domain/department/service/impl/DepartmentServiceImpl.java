package com.thdc.sems.domain.department.service.impl;

import com.thdc.sems.application.dto.request.DepartmentCreateRequest;
import com.thdc.sems.application.dto.response.DepartmentResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.DepartmentMapper;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.department.service.DepartmentService;
import com.thdc.sems.domain.employee.model.Department;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Implementation of DepartmentService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    @Override
    @Cacheable(value = "departments",
               key = "'search:' + (#search == null ? '' : #search) + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public PagedResponse<DepartmentResponse> getAllDepartments(String search, Pageable pageable) {
        Page<Department> departments;
        if (StringUtils.hasText(search)) {
            departments = departmentRepository
                .findByNameContainingIgnoreCaseOrDepartmentCodeContainingIgnoreCase(
                    search.trim(), search.trim(), pageable);
        } else {
            departments = departmentRepository.findAll(pageable);
        }
        List<DepartmentResponse> responses = departmentMapper.toResponseList(departments.getContent());
        return PagedResponse.of(
            responses,
            departments.getNumber(),
            departments.getSize(),
            departments.getTotalElements()
        );
    }

    @Override
    @Cacheable(value = "departments", key = "#id")
    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(Long id) {
        Department department = departmentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Department", id));
        return departmentMapper.toResponse(department);
    }

    @Override
    @CacheEvict(value = "departments", allEntries = true)
    public DepartmentResponse createDepartment(DepartmentCreateRequest request) {
        log.info("Creating new department with code: {}", request.getDepartmentCode());

        if (departmentRepository.existsByDepartmentCode(request.getDepartmentCode())) {
            throw new DuplicateEntityException("Department", "departmentCode", request.getDepartmentCode());
        }
        if (departmentRepository.existsByName(request.getName())) {
            throw new DuplicateEntityException("Department", "name", request.getName());
        }

        Department department = departmentMapper.toEntity(request);
        department = departmentRepository.save(department);
        log.info("Department created successfully with ID: {}", department.getId());
        return departmentMapper.toResponse(department);
    }

    @Override
    @CacheEvict(value = "departments", key = "#id")
    public DepartmentResponse updateDepartment(Long id, DepartmentCreateRequest request) {
        log.info("Updating department with ID: {}", id);

        Department department = departmentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Department", id));

        if (!department.getDepartmentCode().equals(request.getDepartmentCode()) &&
            departmentRepository.existsByDepartmentCode(request.getDepartmentCode())) {
            throw new DuplicateEntityException("Department", "departmentCode", request.getDepartmentCode());
        }
        if (!department.getName().equals(request.getName()) &&
            departmentRepository.existsByName(request.getName())) {
            throw new DuplicateEntityException("Department", "name", request.getName());
        }

        departmentMapper.updateEntityFromRequest(request, department);
        department = departmentRepository.save(department);
        log.info("Department updated successfully with ID: {}", department.getId());
        return departmentMapper.toResponse(department);
    }

    @Override
    @CacheEvict(value = "departments", allEntries = true)
    public void deleteDepartment(Long id) {
        Department department = departmentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Department", id));

        department.setActive(false);
        departmentRepository.save(department);
        log.info("Department deactivated with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByDepartmentCode(String departmentCode) {
        return departmentRepository.existsByDepartmentCode(departmentCode);
    }
}
