package com.thdc.sems.domain.notification.repository;

import com.thdc.sems.domain.notification.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for Notification entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * Finds notifications by user ID.
     *
     * @param userId the user ID
     * @param pageable pagination information
     * @return Page of notifications
     */
    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /**
     * Finds unread notifications by user.
     *
     * @param userId the user ID
     * @return List of unread notifications
     */
    List<Notification> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, Notification.NotificationStatus status);

    /**
     * Counts unread notifications by user.
     *
     * @param userId the user ID
     * @return count of unread notifications
     */
    long countByUserIdAndStatus(Long userId, Notification.NotificationStatus status);

    /**
     * Marks all notifications as read for a user.
     *
     * @param userId the user ID
     * @return number of updated rows
     */
    @Modifying
    @Query("UPDATE Notification n SET n.status = 'READ', n.readAt = :readAt " +
           "WHERE n.userId = :userId AND n.status = 'UNREAD'")
    int markAllAsRead(@Param("userId") Long userId, @Param("readAt") LocalDateTime readAt);

    /**
     * Finds notifications by type.
     *
     * @param type the notification type
     * @param pageable pagination information
     * @return Page of notifications
     */
    Page<Notification> findByType(Notification.NotificationType type, Pageable pageable);

    /**
     * Deletes expired notifications.
     *
     * @param currentTime the current time
     * @return number of deleted rows
     */
    @Modifying
    @Query("DELETE FROM Notification n WHERE n.expiresAt < :currentTime")
    int deleteExpiredNotifications(@Param("currentTime") LocalDateTime currentTime);
}
