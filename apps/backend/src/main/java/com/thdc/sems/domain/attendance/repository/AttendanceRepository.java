package com.thdc.sems.domain.attendance.repository;

import com.thdc.sems.domain.attendance.model.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Attendance entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long>, JpaSpecificationExecutor<Attendance> {

    /**
     * Finds attendance by employee ID and date.
     *
     * @param employeeId the employee ID
     * @param date the attendance date
     * @return Optional containing the attendance record
     */
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    /**
     * Finds attendance by employee ID and date range.
     *
     * @param employeeId the employee ID
     * @param startDate start date
     * @param endDate end date
     * @return List of attendance records
     */
    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
        Long employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Finds attendance by date.
     *
     * @param date the attendance date
     * @param pageable pagination information
     * @return Page of attendance records
     */
    Page<Attendance> findByAttendanceDate(LocalDate date, Pageable pageable);

    /**
     * Finds attendance by status.
     *
     * @param status the attendance status
     * @param pageable pagination information
     * @return Page of attendance records
     */
    Page<Attendance> findByStatus(Attendance.AttendanceStatus status, Pageable pageable);

    /**
     * Counts attendance by employee and status in date range.
     *
     * @param employeeId the employee ID
     * @param status the attendance status
     * @param startDate start date
     * @param endDate end date
     * @return count of attendance records
     */
    long countByEmployeeIdAndStatusAndAttendanceDateBetween(
        Long employeeId, Attendance.AttendanceStatus status, LocalDate startDate, LocalDate endDate);

    /**
     * Finds employees who are late on a specific date.
     *
     * @param date the date
     * @return List of attendance records with late check-in
     */
    List<Attendance> findByAttendanceDateAndIsLateTrue(LocalDate date);

    /**
     * Calculates total working hours for an employee in a date range.
     *
     * @param employeeId the employee ID
     * @param startDate start date
     * @param endDate end date
     * @return total working hours
     */
    @Query("SELECT SUM(a.workingHours) FROM Attendance a WHERE a.employeeId = :employeeId " +
           "AND a.attendanceDate BETWEEN :startDate AND :endDate AND a.workingHours IS NOT NULL")
    Double calculateTotalWorkingHours(@Param("employeeId") Long employeeId,
                                      @Param("startDate") LocalDate startDate,
                                      @Param("endDate") LocalDate endDate);

    /**
     * Finds attendance by department and date.
     *
     * @param date the date
     * @param pageable pagination information
     * @return Page of attendance records with employee details
     */
    @Query("SELECT a FROM Attendance a JOIN Employee e ON a.employeeId = e.id " +
           "WHERE a.attendanceDate = :date AND e.departmentId = :departmentId")
    Page<Attendance> findByDepartmentIdAndDate(@Param("departmentId") Long departmentId,
                                                @Param("date") LocalDate date,
                                                Pageable pageable);

    /**
     * Checks if attendance exists for employee on date.
     *
     * @param employeeId the employee ID
     * @param date the date
     * @return true if attendance exists
     */
    boolean existsByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    /**
     * Finds all attendance records within a date range, ordered by date ascending.
     */
    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateAsc(
        LocalDate from, LocalDate to);

    /**
     * Finds attendance records for a set of employees within a date range, ordered by date ascending.
     */
    List<Attendance> findByEmployeeIdInAndAttendanceDateBetweenOrderByAttendanceDateAsc(
        List<Long> employeeIds, LocalDate from, LocalDate to);

    /**
     * Counts attendance records for a given employee and status in a date range.
     */
    long countByEmployeeIdAndAttendanceDateBetween(
        Long employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Finds all attendance records for a given date.
     */
    List<Attendance> findByAttendanceDate(LocalDate date);
}
