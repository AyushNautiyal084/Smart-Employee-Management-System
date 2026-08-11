package com.thdc.sems.application.dto.response;

import com.thdc.sems.domain.notification.model.Notification;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for notification details.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Notification details")
public class NotificationResponse {

    @Schema(description = "Notification ID", example = "1")
    private Long id;

    @Schema(description = "User ID the notification belongs to", example = "2")
    private Long userId;

    @Schema(description = "Related employee ID", example = "3")
    private Long employeeId;

    @Schema(description = "Notification title", example = "New Leave Request")
    private String title;

    @Schema(description = "Notification message", example = "John Doe has applied for Casual Leave from Aug 10 to Aug 12")
    private String message;

    @Schema(description = "Notification type", example = "LEAVE_REQUEST")
    private Notification.NotificationType type;

    @Schema(description = "Notification status", example = "UNREAD")
    private Notification.NotificationStatus status;

    @Schema(description = "Reference entity type", example = "LEAVE_REQUEST")
    private String referenceType;

    @Schema(description = "Reference entity ID", example = "1")
    private Long referenceId;

    @Schema(description = "Action URL to navigate to", example = "/leave")
    private String actionUrl;

    @Schema(description = "Priority level", example = "NORMAL")
    private String priority;

    @Schema(description = "Created timestamp")
    private LocalDateTime createdAt;
}
