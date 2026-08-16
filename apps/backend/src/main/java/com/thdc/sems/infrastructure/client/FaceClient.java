package com.thdc.sems.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.thdc.sems.domain.common.exception.FaceRecognitionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Synchronous RestClient wrapper around the FastAPI AI face-recognition
 * service (apps/ai-service). All methods throw {@link FaceRecognitionException}
 * on non-2xx responses or connection failures.
 * <p>
 * No authentication header is sent — the AI service has no auth in the
 * current development setup.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class FaceClient {

    private final RestClient restClient;

    public FaceClient(
            @Value("${app.face-recognition.base-url}") String baseUrl,
            @Value("${app.face-recognition.connect-timeout:5000}") int connectTimeout,
            @Value("${app.face-recognition.read-timeout:30000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        log.info("FaceClient initialised — base-url={}", baseUrl);
    }

    // -----------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------

    /**
     * Register (enroll) a face. POST /faces/register
     */
    public RegisterResult registerFace(String personId, byte[] imageBytes) {
        return postMultipart("/faces/register", parts -> {
            parts.add("person_id", personId);
            parts.add("image", byteArray(imageBytes));
        }, RegisterResult.class);
    }

    /**
     * Retrieve a face record. GET /faces/{person_id}?include_embedding=true
     */
    public FaceRecord getFace(String personId, boolean includeEmbedding) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/faces/{person_id}")
                            .queryParam("include_embedding", includeEmbedding)
                            .build(personId))
                    .retrieve()
                    .body(FaceRecord.class);
        } catch (Exception ex) {
            throw new FaceRecognitionException("Failed to get face for " + personId, ex);
        }
    }

    /**
     * Delete a face. DELETE /faces/{person_id}
     */
    public void deleteFace(String personId) {
        try {
            restClient.delete()
                    .uri("/faces/{person_id}", personId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            throw new FaceRecognitionException("Failed to delete face for " + personId, ex);
        }
    }

    /**
     * Match an image against enrolled faces. POST /faces/match
     */
    public MatchResult matchFace(byte[] imageBytes, Double threshold, Integer topK) {
        return postMultipart("/faces/match", parts -> {
            parts.add("image", byteArray(imageBytes));
            if (threshold != null) parts.add("threshold", String.valueOf(threshold));
            if (topK != null) parts.add("top_k", String.valueOf(topK));
        }, MatchResult.class);
    }

    /**
     * Detect faces in an image. POST /faces/detect
     */
    public DetectResult detectFaces(byte[] imageBytes) {
        return postMultipart("/faces/detect", parts ->
                parts.add("image", byteArray(imageBytes)),
                DetectResult.class);
    }

    /**
     * Verify attendance via liveness check + face match. POST /attendance/verify
     */
    public VerifyResult verifyAttendance(
            List<byte[]> frames,
            String expectedPersonId,
            Boolean requireLiveness) {
        return postMultipart("/attendance/verify", parts -> {
            for (int i = 0; i < frames.size(); i++) {
                parts.add("frames", byteArray(frames.get(i)));
            }
            if (expectedPersonId != null) parts.add("expected_person_id", expectedPersonId);
            if (requireLiveness != null) parts.add("require_liveness", String.valueOf(requireLiveness));
        }, VerifyResult.class);
    }

    // -----------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------

    private <T> T postMultipart(
            String path,
            java.util.function.Consumer<MultiValueMap<String, Object>> partsBuilder,
            Class<T> responseType) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        partsBuilder.accept(parts);
        try {
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts)
                    .retrieve()
                    .body(responseType);
        } catch (FaceRecognitionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new FaceRecognitionException("AI service call failed on " + path, ex);
        }
    }

    private static ByteArrayResource byteArray(byte[] data) {
        return new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return "image.png";
            }
        };
    }

    // -----------------------------------------------------------------
    // Internal record types — JSON-mapped from AI service responses
    // -----------------------------------------------------------------

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RegisterResult(
            String personId,
            boolean created,
            int embeddingDim,
            Instant createdAt,
            Instant updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FaceRecord(
            String personId,
            Instant createdAt,
            Instant updatedAt,
            Map<String, Object> metadata,
            float[] embedding) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MatchResult(
            boolean matched,
            double threshold,
            MatchCandidate topCandidate,
            List<MatchCandidate> candidates) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MatchCandidate(
            String personId,
            double score) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record VerifyResult(
            boolean verified,
            String personId,
            double matchScore,
            double threshold,
            LivenessInfo liveness,
            List<MatchCandidate> candidates) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record LivenessInfo(
            boolean passed,
            String verdict,
            int blinksDetected,
            int framesAnalyzed,
            List<String> reasons) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record DetectResult(
            List<DetectedFace> faces,
            int imageWidth,
            int imageHeight) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record DetectedFace(
            Bbox bbox,
            List<List<Float>> landmarks,
            double confidence,
            List<Float> embedding) {}

    record Bbox(double x1, double y1, double x2, double y2) {}
}
