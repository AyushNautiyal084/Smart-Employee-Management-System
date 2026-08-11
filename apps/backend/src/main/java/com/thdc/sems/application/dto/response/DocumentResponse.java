package com.thdc.sems.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for employee document data.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Employee document response data")
public class DocumentResponse {

    @Schema(description = "Document ID")
    private Long id;

    @Schema(description = "Employee ID this document belongs to")
    private Long employeeId;

    @Schema(description = "Document type (e.g., RESUME, ID_PROOF, OFFER_LETTER)")
    private String documentType;

    @Schema(description = "Display name of the document")
    private String documentName;

    @Schema(description = "Original filename as uploaded")
    private String originalFilename;

    @Schema(description = "File size in bytes")
    private Long fileSize;

    @Schema(description = "MIME type (e.g., application/pdf)")
    private String mimeType;

    @Schema(description = "Optional document description")
    private String description;

    @Schema(description = "Username of the uploader")
    private String uploadedBy;

    @Schema(description = "Timestamp when document was uploaded")
    private LocalDateTime uploadedAt;
}
