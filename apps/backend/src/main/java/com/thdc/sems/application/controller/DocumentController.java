package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.DocumentResponse;
import com.thdc.sems.domain.employee.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST Controller for Employee Document operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Employee Documents", description = "API endpoints for employee document management")
@RestController
@RequestMapping("/api/v1/employees/{employeeId}/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @Operation(summary = "Upload a document", description = "Uploads a document for an employee")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponse>> uploadDocument(
        @PathVariable Long employeeId,
        @Parameter(description = "The document file") @RequestParam("file") MultipartFile file,
        @Parameter(description = "Document type (e.g., RESUME, ID_PROOF, OFFER_LETTER)") @RequestParam String documentType,
        @Parameter(description = "Optional display name") @RequestParam(required = false) String documentName,
        @Parameter(description = "Optional description") @RequestParam(required = false) String description) {

        String uploadedBy = "system"; // In real app, extract from SecurityContext
        DocumentResponse response = documentService.uploadDocument(
            employeeId, file, documentType, documentName, description, uploadedBy);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Document uploaded successfully", response));
    }

    @Operation(summary = "List employee documents", description = "Returns all documents for an employee")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'EMPLOYEE', 'MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getDocuments(
        @PathVariable Long employeeId) {
        List<DocumentResponse> response = documentService.getDocuments(employeeId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get document metadata", description = "Returns metadata for a specific document")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'EMPLOYEE', 'MANAGER')")
    @GetMapping("/{documentId}")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocument(
        @PathVariable Long employeeId,
        @PathVariable Long documentId) {
        DocumentResponse response = documentService.getDocumentById(employeeId, documentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Download a document", description = "Downloads the actual file content")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'EMPLOYEE', 'MANAGER')")
    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(
        @PathVariable Long employeeId,
        @PathVariable Long documentId) {
        Resource resource = documentService.downloadDocument(employeeId, documentId);

        String filename = resource.getFilename() != null ? resource.getFilename() : "document";
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + filename + "\"")
            .body(resource);
    }

    @Operation(summary = "Delete a document", description = "Deletes a document and its stored file")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @DeleteMapping("/{documentId}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
        @PathVariable Long employeeId,
        @PathVariable Long documentId) {
        documentService.deleteDocument(employeeId, documentId);
        return ResponseEntity.ok(ApiResponse.success("Document deleted successfully", null));
    }
}
