package com.thdc.sems.domain.leave.repository;

import com.thdc.sems.domain.leave.model.LeaveRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository interface for LeaveRequest entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {

    /**
     * Finds leave requests by employee ID.
     *
     * @param employeeId the employee ID
     * @param pageable pagination information
     * @return Page of leave requests
     */
    Page<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId, Pageable pageable);

    /**
     * Finds leave requests by status.
     *
     * @param status the leave status
     * @param pageable pagination information
     * @return Page of leave requests
     */
    Page<LeaveRequest> findByStatusOrderByCreatedAtDesc(LeaveRequest.LeaveStatus status, Pageable pageable);

    /**
     * Finds leave requests by approver ID.
     *
     * @param approverId the approver ID
     * @param pageable pagination information
     * @return Page of leave requests
     */
    Page<LeaveRequest> findByApproverIdOrderByCreatedAtDesc(Long approverId, Pageable pageable);

    /**
     * Finds leave requests by employee and date range.
     *
     * @param employeeId the employee ID
     * @param startDate start date
     * @param endDate end date
     * @return List of leave requests
     */
    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employeeId = :employeeId " +
           "AND lr.status IN ('PENDING', 'APPROVED') " +
           "AND ((lr.startDate BETWEEN :startDate AND :endDate) " +
           "OR (lr.endDate BETWEEN :startDate AND :endDate) " +
           "OR (lr.startDate <= :startDate AND lr.endDate >= :endDate))")
    List<LeaveRequest> findOverlappingLeaves(@Param("employeeId") Long employeeId,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);

    /**
     * Counts leave requests by employee and status in a year.
     *
     * @param employeeId the employee ID
     * @param status the leave status
     * @param year the year
     * @return count of leave requests
     */
    @Query("SELECT COUNT(lr) FROM LeaveRequest lr WHERE lr.employeeId = :employeeId " +
           "AND lr.status = :status AND YEAR(lr.startDate) = :year")
    long countByEmployeeIdAndStatusAndYear(@Param("employeeId") Long employeeId,
                                            @Param("status") LeaveRequest.LeaveStatus status,
                                            @Param("year") int year);

    /**
     * Finds leave requests by leave type and year.
     *
     * @param leaveType the leave type
     * @param year the year
     * @param pageable pagination information
     * @return Page of leave requests
     */
    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.leaveType = :leaveType " +
           "AND YEAR(lr.startDate) = :year")
    Page<LeaveRequest> findByLeaveTypeAndYear(@Param("leaveType") LeaveRequest.LeaveType leaveType,
                                               @Param("year") int year,
                                               Pageable pageable);

    /**
     * Finds leave requests for a list of employee IDs.
     *
     * @param employeeIds the employee IDs
     * @param pageable    pagination information
     * @return Page of leave requests
     */
    Page<LeaveRequest> findByEmployeeIdInOrderByCreatedAtDesc(List<Long> employeeIds, Pageable pageable);

    /**
     * Finds pending leave requests for approver.
     *
     * @param approverId the approver ID
     * @return List of pending leave requests
     */
    List<LeaveRequest> findByApproverIdAndStatusOrderByCreatedAtAsc(Long approverId, LeaveRequest.LeaveStatus status);

    /**
     * Finds approved leave requests overlapping the given date range.
     *
     * @param startDate range start
     * @param endDate   range end
     * @return List of approved leave requests
     */
    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.status = 'APPROVED' " +
           "AND lr.startDate <= :endDate AND lr.endDate >= :startDate")
    List<LeaveRequest> findApprovedInRange(@Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate);

    /**
     * Finds leave requests for a set of employees with the given status
     * that overlap the given date (startDate <= :maxStartDate AND endDate >= :minEndDate).
     *
     * @param employeeIds the employee IDs
     * @param status the leave status
     * @param maxStartDate upper bound for start date
     * @param minEndDate lower bound for end date
     * @return List of overlapping leave requests
     */
    List<LeaveRequest> findByEmployeeIdInAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        List<Long> employeeIds, LeaveRequest.LeaveStatus status,
        LocalDate maxStartDate, LocalDate minEndDate);

    /**
     * Finds leave requests for a set of employees with the given status
     * that start within a date range.
     *
     * @param employeeIds the employee IDs
     * @param status the leave status
     * @param start range start
     * @param end range end
     * @return List of leave requests starting in the range
     */
    List<LeaveRequest> findByEmployeeIdInAndStatusAndStartDateBetween(
        List<Long> employeeIds, LeaveRequest.LeaveStatus status,
        LocalDate start, LocalDate end);

    /**
     * Calculates total leave days for an employee by type and year.
     *
     * @param employeeId the employee ID
     * @param leaveType the leave type
     * @param year the year
     * @return total days
     */
    @Query("SELECT SUM(lr.totalDays) FROM LeaveRequest lr WHERE lr.employeeId = :employeeId " +
           "AND lr.leaveType = :leaveType AND lr.status = 'APPROVED' AND YEAR(lr.startDate) = :year")
    Integer calculateTotalLeaveDays(@Param("employeeId") Long employeeId,
                                     @Param("leaveType") LeaveRequest.LeaveType leaveType,
                                     @Param("year") int year);
}
