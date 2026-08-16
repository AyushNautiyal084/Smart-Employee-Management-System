package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.FaceStatusResponse;
import com.thdc.sems.application.dto.response.FaceVerifyResponse;
import com.thdc.sems.domain.face.service.FaceRecognitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * REST controller for face-enrollment, status, and matching endpoints.
 * <p>
 * All endpoints delegate to {@link FaceRecognitionService} which
 * communicates with the FastAPI AI service via {@code FaceClient}.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Face Recognition", description = "Face enrollment, status, and matching")
@RestController
@RequestMapping("/api/v1/face")
@RequiredArgsConstructor
public class FaceRecognitionController {

    private final FaceRecognitionService faceRecognitionService;

    // -----------------------------------------------------------------
    // GET status
    // -----------------------------------------------------------------

    @Operation(summary = "Get face registration status", description = "Returns face registration status for an employee")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<FaceStatusResponse>> getFaceStatus(
            @PathVariable Long employeeId) {
        FaceStatusResponse status = faceRecognitionService.getFaceStatus(employeeId);
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    // -----------------------------------------------------------------
    // ENROLL
    // -----------------------------------------------------------------

    @Operation(summary = "Enroll face", description = "Register a face image for an employee via the AI face-recognition service")
    @PreAuthorize("hasAuthority('EMPLOYEE:UPDATE') or hasRole('ADMIN') or hasRole('HR')")
    @PostMapping(value = "/enroll/{employeeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<FaceStatusResponse>> enrollFace(
            @PathVariable Long employeeId,
            @Parameter(description = "Face image file") @RequestParam("file") MultipartFile file,
            @Parameter(description = "Registration source tag")
            @RequestParam(value = "registrationSource", required = false) String registrationSource) throws IOException {
        FaceStatusResponse status = faceRecognitionService.enrollFace(
                employeeId, file.getBytes(), registrationSource);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Face enrolled successfully", status));
    }

    // -----------------------------------------------------------------
    // DELETE
    // -----------------------------------------------------------------

    @Operation(summary = "Remove face registration", description = "Delete the face registration for an employee from both the AI service and local database")
    @PreAuthorize("hasAuthority('EMPLOYEE:DELETE') or hasRole('ADMIN')")
    @DeleteMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Void>> deleteFace(@PathVariable Long employeeId) {
        faceRecognitionService.deleteFaceRegistration(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Face registration removed", null));
    }

    // -----------------------------------------------------------------
    // MATCH
    // -----------------------------------------------------------------

    @Operation(summary = "Match face against enrolled gallery", description = "Upload a face image to match against all enrolled faces in the AI service")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @PostMapping(value = "/match", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<FaceVerifyResponse>> matchFace(
            @Parameter(description = "Face image file") @RequestParam("file") MultipartFile file,
            @Parameter(description = "Match threshold override (0.0–1.0)")
            @RequestParam(value = "threshold", required = false) Double threshold) throws IOException {
        FaceVerifyResponse result = faceRecognitionService.matchFace(file.getBytes(), threshold);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
