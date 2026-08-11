package com.thdc.sems.domain.designation.service.impl;

import com.thdc.sems.application.dto.request.DesignationCreateRequest;
import com.thdc.sems.application.dto.response.DesignationResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.application.mapper.DesignationMapper;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.designation.service.DesignationService;
import com.thdc.sems.domain.employee.model.Designation;
import com.thdc.sems.domain.employee.repository.DesignationRepository;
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
 * Implementation of DesignationService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DesignationServiceImpl implements DesignationService {

    private final DesignationRepository designationRepository;
    private final DesignationMapper designationMapper;

    @Override
    @Cacheable(value = "designations",
               key = "'search:' + (#search == null ? '' : #search) + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public PagedResponse<DesignationResponse> getAllDesignations(String search, Pageable pageable) {
        Page<Designation> designations;
        if (StringUtils.hasText(search)) {
            designations = designationRepository
                .findByNameContainingIgnoreCaseOrDesignationCodeContainingIgnoreCase(
                    search.trim(), search.trim(), pageable);
        } else {
            designations = designationRepository.findAll(pageable);
        }
        List<DesignationResponse> responses = designationMapper.toResponseList(designations.getContent());
        return PagedResponse.of(
            responses,
            designations.getNumber(),
            designations.getSize(),
            designations.getTotalElements()
        );
    }

    @Override
    @Cacheable(value = "designations", key = "#id")
    @Transactional(readOnly = true)
    public DesignationResponse getDesignationById(Long id) {
        Designation designation = designationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Designation", id));
        return designationMapper.toResponse(designation);
    }

    @Override
    @CacheEvict(value = "designations", allEntries = true)
    public DesignationResponse createDesignation(DesignationCreateRequest request) {
        log.info("Creating new designation with code: {}", request.getDesignationCode());

        if (designationRepository.existsByDesignationCode(request.getDesignationCode())) {
            throw new DuplicateEntityException("Designation", "designationCode", request.getDesignationCode());
        }
        if (designationRepository.existsByName(request.getName())) {
            throw new DuplicateEntityException("Designation", "name", request.getName());
        }

        Designation designation = designationMapper.toEntity(request);
        designation = designationRepository.save(designation);
        log.info("Designation created successfully with ID: {}", designation.getId());
        return designationMapper.toResponse(designation);
    }

    @Override
    @CacheEvict(value = "designations", key = "#id")
    public DesignationResponse updateDesignation(Long id, DesignationCreateRequest request) {
        log.info("Updating designation with ID: {}", id);

        Designation designation = designationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Designation", id));

        if (!designation.getDesignationCode().equals(request.getDesignationCode()) &&
            designationRepository.existsByDesignationCode(request.getDesignationCode())) {
            throw new DuplicateEntityException("Designation", "designationCode", request.getDesignationCode());
        }
        if (!designation.getName().equals(request.getName()) &&
            designationRepository.existsByName(request.getName())) {
            throw new DuplicateEntityException("Designation", "name", request.getName());
        }

        designationMapper.updateEntityFromRequest(request, designation);
        designation = designationRepository.save(designation);
        log.info("Designation updated successfully with ID: {}", designation.getId());
        return designationMapper.toResponse(designation);
    }

    @Override
    @CacheEvict(value = "designations", allEntries = true)
    public void deleteDesignation(Long id) {
        Designation designation = designationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Designation", id));

        designation.setActive(false);
        designationRepository.save(designation);
        log.info("Designation deactivated with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByDesignationCode(String designationCode) {
        return designationRepository.existsByDesignationCode(designationCode);
    }
}
