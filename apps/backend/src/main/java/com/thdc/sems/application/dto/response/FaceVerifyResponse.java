package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for face matching / verification results.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaceVerifyResponse {

    private Boolean matched;
    private String matchedPersonId;
    private Double matchScore;
    private Double threshold;
    private String livenessVerdict;
    private Boolean livenessPassed;
    private Integer blinksDetected;
    private List<Candidate> candidates;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Candidate {
        private String personId;
        private double score;
    }
}
