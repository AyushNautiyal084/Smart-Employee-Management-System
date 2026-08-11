package com.thdc.sems.domain.notification.service.impl;

import com.thdc.sems.application.dto.response.NotificationResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.notification.model.Notification;
import com.thdc.sems.domain.notification.repository.NotificationRepository;
import com.thdc.sems.domain.notification.service.NotificationService;
import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of NotificationService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Override
    public NotificationResponse createNotification(Long userId, Long employeeId, String title, String message,
                                                   Notification.NotificationType type, String referenceType,
                                                   Long referenceId, String actionUrl) {
        Notification notification = Notification.builder()
            .userId(userId)
            .employeeId(employeeId)
            .title(title)
            .message(message)
            .type(type)
            .status(Notification.NotificationStatus.UNREAD)
            .referenceType(referenceType)
            .referenceId(referenceId)
            .actionUrl(actionUrl)
            .sentAt(LocalDateTime.now())
            .deliveryChannel("IN_APP")
            .priority("NORMAL")
            .build();
        notification = notificationRepository.save(notification);
        log.debug("Notification created for user ID: {}", userId);
        return toResponse(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> getNotifications(Pageable pageable) {
        User currentUser = getCurrentUser();
        Page<Notification> notifications = notificationRepository
            .findByUserIdOrderByCreatedAtDesc(currentUser.getId(), pageable);
        List<NotificationResponse> responses = notifications.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return PagedResponse.of(responses, notifications.getNumber(), notifications.getSize(),
            notifications.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        User currentUser = getCurrentUser();
        return notificationRepository.countByUserIdAndStatus(currentUser.getId(),
            Notification.NotificationStatus.UNREAD);
    }

    @Override
    public NotificationResponse markAsRead(Long notificationId) {
        User currentUser = getCurrentUser();
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new EntityNotFoundException("Notification", notificationId));

        if (!notification.getUserId().equals(currentUser.getId())) {
            throw new BusinessRuleViolationException(
                "You can only mark your own notifications as read", "NOTIFICATION_ACCESS_DENIED");
        }

        notification.markAsRead();
        notificationRepository.save(notification);
        log.debug("Notification {} marked as read", notificationId);
        return toResponse(notification);
    }

    @Override
    public int markAllAsRead() {
        User currentUser = getCurrentUser();
        int updated = notificationRepository.markAllAsRead(currentUser.getId(), LocalDateTime.now());
        log.debug("Marked {} notifications as read for user ID: {}", updated, currentUser.getId());
        return updated;
    }

    private User getCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new EntityNotFoundException("User", username));
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
            .id(notification.getId())
            .userId(notification.getUserId())
            .employeeId(notification.getEmployeeId())
            .title(notification.getTitle())
            .message(notification.getMessage())
            .type(notification.getType())
            .status(notification.getStatus())
            .referenceType(notification.getReferenceType())
            .referenceId(notification.getReferenceId())
            .actionUrl(notification.getActionUrl())
            .priority(notification.getPriority())
            .createdAt(notification.getCreatedAt())
            .build();
    }
}
