package com.thdc.sems.domain.report.repository;

import com.thdc.sems.domain.report.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for AuditLog entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {

    /**
     * Finds audit logs by user ID.
     *
     * @param userId the user ID
     * @param pageable pagination information
     * @return Page of audit logs
     */
    Page<AuditLog> findByUserIdOrderByTimestampDesc(Long userId, Pageable pageable);

    /**
     * Finds audit logs by entity type and ID.
     *
     * @param entityType the entity type
     * @param entityId the entity ID
     * @param pageable pagination information
     * @return Page of audit logs
     */
    Page<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(String entityType, Long entityId, Pageable pageable);

    /**
     * Finds audit logs by action.
     *
     * @param action the audit action
     * @param pageable pagination information
     * @return Page of audit logs
     */
    Page<AuditLog> findByActionOrderByTimestampDesc(AuditLog.AuditAction action, Pageable pageable);

    /**
     * Finds audit logs within a date range.
     *
     * @param startDateTime start date time
     * @param endDateTime end date time
     * @param pageable pagination information
     * @return Page of audit logs
     */
    Page<AuditLog> findByTimestampBetweenOrderByTimestampDesc(LocalDateTime startDateTime, LocalDateTime endDateTime, Pageable pageable);

    /**
     * Finds audit logs by module.
     *
     * @param module the module name
     * @param pageable pagination information
     * @return Page of audit logs
     */
    Page<AuditLog> findByModuleOrderByTimestampDesc(String module, Pageable pageable);

    /**
     * Counts audit logs by action in date range.
     *
     * @param action the audit action
     * @param startDateTime start date time
     * @param endDateTime end date time
     * @return count of audit logs
     */
    long countByActionAndTimestampBetween(AuditLog.AuditAction action, LocalDateTime startDateTime, LocalDateTime endDateTime);

    /**
     * Finds recent login activities for a user.
     *
     * @param userId the user ID
     * @param limit the number of records to return
     * @return List of audit logs
     */
    @Query("SELECT al FROM AuditLog al WHERE al.userId = :userId " +
           "AND al.action IN ('LOGIN', 'LOGOUT', 'LOGIN_FAILED') " +
           "ORDER BY al.timestamp DESC LIMIT :limit")
    List<AuditLog> findRecentLoginActivities(@Param("userId") Long userId, @Param("limit") int limit);

    /**
     * Finds the most recent audit log entries globally, ordered by timestamp descending.
     */
    @Query("SELECT al FROM AuditLog al ORDER BY al.timestamp DESC LIMIT :limit")
    List<AuditLog> findTopNRecentActivity(@Param("limit") int limit);

    /**
     * Finds recent activity for a set of user IDs (manager's reportees + self).
     */
    @Query("SELECT al FROM AuditLog al WHERE al.userId IN :userIds ORDER BY al.timestamp DESC LIMIT :limit")
    List<AuditLog> findTopNRecentActivityByUserIds(@Param("userIds") List<Long> userIds, @Param("limit") int limit);

    /**
     * Finds recent activity for a set of employee IDs (manager's reportees).
     */
    @Query("SELECT al FROM AuditLog al WHERE al.employeeId IN :employeeIds ORDER BY al.timestamp DESC LIMIT :limit")
    List<AuditLog> findTopNRecentActivityByEmployeeIds(@Param("employeeIds") List<Long> employeeIds, @Param("limit") int limit);
}
