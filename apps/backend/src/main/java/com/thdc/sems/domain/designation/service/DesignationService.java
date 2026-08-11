package com.thdc.sems.domain.designation.service;

import com.thdc.sems.application.dto.request.DesignationCreateRequest;
import com.thdc.sems.application.dto.response.DesignationResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for Designation operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface DesignationService {

    /**
     * Gets all designations, optionally filtered by search term, with pagination.
     *
     * @param search   optional search term matching name or code
     * @param pageable pagination information
     * @return paged response of designations
     */
    PagedResponse<DesignationResponse> getAllDesignations(String search, Pageable pageable);

    /**
     * Gets a designation by ID.
     *
     * @param id the designation ID
     * @return the designation response
     */
    DesignationResponse getDesignationById(Long id);

    /**
     * Creates a new designation.
     *
     * @param request the designation creation request
     * @return the created designation response
     */
    DesignationResponse createDesignation(DesignationCreateRequest request);

    /**
     * Updates an existing designation.
     *
     * @param id      the designation ID
     * @param request the designation update request
     * @return the updated designation response
     */
    DesignationResponse updateDesignation(Long id, DesignationCreateRequest request);

    /**
     * Deactivates a designation (soft deactivation via active flag).
     *
     * @param id the designation ID
     */
    void deleteDesignation(Long id);

    /**
     * Checks if a designation code exists.
     *
     * @param designationCode the designation code
     * @return true if exists
     */
    boolean existsByDesignationCode(String designationCode);
}
