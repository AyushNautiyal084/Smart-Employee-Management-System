package com.thdc.sems.domain.leave.service;

import com.thdc.sems.application.dto.request.HolidayCreateRequest;
import com.thdc.sems.application.dto.response.HolidayResponse;

import java.util.List;

/**
 * Service interface for holiday operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface HolidayService {

    /**
     * Retrieves holidays for a given year.
     *
     * @param year the holiday year
     * @return list of holidays
     */
    List<HolidayResponse> getHolidaysByYear(Integer year);

    /**
     * Retrieves all holidays across years.
     *
     * @return list of holidays
     */
    List<HolidayResponse> getAllHolidays();

    /**
     * Retrieves a holiday by its ID.
     *
     * @param id the holiday ID
     * @return the holiday
     */
    HolidayResponse getHolidayById(Long id);

    /**
     * Creates a new holiday.
     *
     * @param request the holiday details
     * @return the created holiday
     */
    HolidayResponse createHoliday(HolidayCreateRequest request);

    /**
     * Updates an existing holiday.
     *
     * @param id      the holiday ID
     * @param request the updated holiday details
     * @return the updated holiday
     */
    HolidayResponse updateHoliday(Long id, HolidayCreateRequest request);

    /**
     * Deletes a holiday.
     *
     * @param id the holiday ID
     */
    void deleteHoliday(Long id);
}
