package com.thdc.sems.domain.leave.service.impl;

import com.thdc.sems.application.dto.request.HolidayCreateRequest;
import com.thdc.sems.application.dto.response.HolidayResponse;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.leave.model.Holiday;
import com.thdc.sems.domain.leave.repository.HolidayRepository;
import com.thdc.sems.domain.leave.service.HolidayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of HolidayService providing CRUD operations for holidays.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class HolidayServiceImpl implements HolidayService {

    private final HolidayRepository holidayRepository;

    @Override
    @Cacheable(value = "holidays", key = "'year:' + (#year == null ? T(java.time.LocalDate).now().getYear() : #year)")
    @Transactional(readOnly = true)
    public List<HolidayResponse> getHolidaysByYear(Integer year) {
        int holidayYear = year != null ? year : LocalDate.now().getYear();
        return holidayRepository.findByYearAndActiveTrueOrderByHolidayDateAsc(holidayYear)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "holidays", key = "'all'")
    @Transactional(readOnly = true)
    public List<HolidayResponse> getAllHolidays() {
        return holidayRepository.findAll(Sort.by(Sort.Direction.ASC, "holidayDate"))
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "holidays", key = "'id:' + #id")
    @Transactional(readOnly = true)
    public HolidayResponse getHolidayById(Long id) {
        return toResponse(getHoliday(id));
    }

    @Override
    @CacheEvict(value = "holidays", allEntries = true)
    public HolidayResponse createHoliday(HolidayCreateRequest request) {
        if (holidayRepository.existsByHolidayDate(request.getHolidayDate())) {
            throw new DuplicateEntityException("Holiday", "holidayDate", request.getHolidayDate());
        }

        Holiday holiday = Holiday.builder()
            .name(request.getName())
            .holidayDate(request.getHolidayDate())
            .holidayType(request.getHolidayType() != null ? request.getHolidayType() : Holiday.HolidayType.PUBLIC)
            .description(request.getDescription())
            .isRecurring(Boolean.TRUE.equals(request.getIsRecurring()))
            .year(request.getYear() != null ? request.getYear() : request.getHolidayDate().getYear())
            .active(true)
            .build();
        holiday = holidayRepository.save(holiday);
        log.info("Holiday created with ID: {}", holiday.getId());
        return toResponse(holiday);
    }

    @Override
    @CacheEvict(value = "holidays", allEntries = true)
    public HolidayResponse updateHoliday(Long id, HolidayCreateRequest request) {
        Holiday holiday = getHoliday(id);

        if (holidayRepository.existsByHolidayDateAndIdNot(request.getHolidayDate(), id)) {
            throw new DuplicateEntityException("Holiday", "holidayDate", request.getHolidayDate());
        }

        holiday.setName(request.getName());
        holiday.setHolidayDate(request.getHolidayDate());
        holiday.setHolidayType(request.getHolidayType() != null ? request.getHolidayType() : holiday.getHolidayType());
        holiday.setDescription(request.getDescription());
        holiday.setIsRecurring(Boolean.TRUE.equals(request.getIsRecurring()));
        holiday.setYear(request.getYear() != null ? request.getYear() : request.getHolidayDate().getYear());
        holiday = holidayRepository.save(holiday);
        log.info("Holiday updated with ID: {}", id);
        return toResponse(holiday);
    }

    @Override
    @CacheEvict(value = "holidays", allEntries = true)
    public void deleteHoliday(Long id) {
        Holiday holiday = getHoliday(id);
        holiday.setActive(false);
        holidayRepository.save(holiday);
        log.info("Holiday deactivated with ID: {}", id);
    }

    private Holiday getHoliday(Long id) {
        return holidayRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Holiday", id));
    }

    private HolidayResponse toResponse(Holiday holiday) {
        return HolidayResponse.builder()
            .id(holiday.getId())
            .name(holiday.getName())
            .holidayDate(holiday.getHolidayDate())
            .holidayType(holiday.getHolidayType())
            .description(holiday.getDescription())
            .isRecurring(holiday.getIsRecurring())
            .year(holiday.getYear())
            .active(holiday.getActive())
            .build();
    }
}
