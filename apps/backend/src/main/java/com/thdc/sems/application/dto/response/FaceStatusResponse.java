package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for face registration status.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaceStatusResponse {

    private Long employeeId;
    private Boolean faceRegistered;
    private String personId;
    private String status;
    private LocalDateTime enrolledAt;
    private LocalDateTime lastVerifiedAt;
    private Integer embeddingDim;
    private Double qualityScore;
}
