package com.thdc.sems.domain.leave.repository;

import com.thdc.sems.domain.leave.model.Holiday;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository interface for Holiday entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface HolidayRepository extends JpaRepository<Holiday, Long> {

    /**
     * Finds holidays by year.
     *
     * @param year the year
     * @return list of holidays
     */
    List<Holiday> findByYearOrderByHolidayDateAsc(Integer year);

    /**
     * Finds active holidays by year.
     *
     * @param year the year
     * @return list of active holidays
     */
    List<Holiday> findByYearAndActiveTrueOrderByHolidayDateAsc(Integer year);

    /**
     * Checks if a holiday already exists on the given date.
     *
     * @param holidayDate the date to check
     * @return true if exists
     */
    boolean existsByHolidayDate(LocalDate holidayDate);

    /**
     * Checks if a holiday exists on the given date excluding a specific ID.
     *
     * @param holidayDate the date
     * @param id the holiday ID to exclude
     * @return true if another holiday exists on that date
     */
    boolean existsByHolidayDateAndIdNot(LocalDate holidayDate, Long id);
}
