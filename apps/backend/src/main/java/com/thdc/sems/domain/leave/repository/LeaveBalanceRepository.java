package com.thdc.sems.domain.leave.repository;

import com.thdc.sems.domain.leave.model.LeaveBalance;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for LeaveBalance entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    /**
     * Finds leave balance by employee and leave type.
     *
     * @param employeeId the employee ID
     * @param leaveType the leave type
     * @param year the year
     * @return Optional containing the leave balance
     */
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeAndYear(Long employeeId,
                                                                LeaveRequest.LeaveType leaveType,
                                                                Integer year);

    /**
     * Finds all leave balances for an employee in a year.
     *
     * @param employeeId the employee ID
     * @param year the year
     * @return List of leave balances
     */
    List<LeaveBalance> findByEmployeeIdAndYear(Long employeeId, Integer year);

    /**
     * Updates used leave days.
     *
     * @param employeeId the employee ID
     * @param leaveType the leave type
     * @param year the year
     * @param days the days to add
     * @return number of updated rows
     */
    @Modifying
    @Query("UPDATE LeaveBalance lb SET lb.used = lb.used + :days, " +
           "lb.available = lb.available - :days WHERE lb.employeeId = :employeeId " +
           "AND lb.leaveType = :leaveType AND lb.year = :year")
    int updateUsedDays(@Param("employeeId") Long employeeId,
                       @Param("leaveType") LeaveRequest.LeaveType leaveType,
                       @Param("year") Integer year,
                       @Param("days") Integer days);

    /**
     * Finds leave balances by year.
     *
     * @param year the year
     * @return List of leave balances
     */
    List<LeaveBalance> findByYear(Integer year);
}
