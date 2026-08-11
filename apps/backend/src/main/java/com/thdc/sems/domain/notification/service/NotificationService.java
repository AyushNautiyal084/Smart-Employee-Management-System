package com.thdc.sems.domain.notification.service;

import com.thdc.sems.application.dto.response.NotificationResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.notification.model.Notification;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for notification operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface NotificationService {

    /**
     * Creates a new notification for a user.
     *
     * @param userId        the recipient user ID
     * @param employeeId    the related employee ID (may be null)
     * @param title         the notification title
     * @param message       the notification message
     * @param type          the notification type
     * @param referenceType the referenced entity type
     * @param referenceId   the referenced entity ID
     * @param actionUrl     the action URL to navigate to
     * @return the created notification
     */
    NotificationResponse createNotification(Long userId, Long employeeId, String title, String message,
                                            Notification.NotificationType type, String referenceType,
                                            Long referenceId, String actionUrl);

    /**
     * Retrieves notifications for the current user.
     *
     * @param pageable pagination information
     * @return paged notifications
     */
    PagedResponse<NotificationResponse> getNotifications(Pageable pageable);

    /**
     * Retrieves the unread notification count for the current user.
     *
     * @return unread count
     */
    long getUnreadCount();

    /**
     * Marks a single notification as read for the current user.
     *
     * @param notificationId the notification ID
     * @return the updated notification
     */
    NotificationResponse markAsRead(Long notificationId);

    /**
     * Marks all notifications as read for the current user.
     *
     * @return number of notifications marked read
     */
    int markAllAsRead();
}
