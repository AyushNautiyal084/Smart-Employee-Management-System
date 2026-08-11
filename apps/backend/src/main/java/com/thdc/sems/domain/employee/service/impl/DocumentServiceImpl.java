package com.thdc.sems.domain.employee.service.impl;

import com.thdc.sems.application.dto.response.DocumentResponse;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.employee.model.EmployeeDocument;
import com.thdc.sems.domain.employee.repository.EmployeeDocumentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.employee.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of DocumentService.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;

    private static final String BASE_UPLOAD_DIR = "uploads/employee-documents";
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    @Override
    public DocumentResponse uploadDocument(Long employeeId, MultipartFile file,
                                           String documentType, String documentName,
                                           String description, String uploadedBy) {
        // Verify employee exists
        if (!employeeRepository.existsById(employeeId)) {
            throw new EntityNotFoundException("Employee", employeeId);
        }

        // Validate file
        if (file.isEmpty()) {
            throw new BusinessRuleViolationException("Uploaded file must not be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessRuleViolationException(
                String.format("File size exceeds maximum allowed size of %d MB", MAX_FILE_SIZE / (1024 * 1024)));
        }

        // Create storage directory
        Path employeeDir = Paths.get(BASE_UPLOAD_DIR, String.valueOf(employeeId));
        try {
            Files.createDirectories(employeeDir);
        } catch (IOException e) {
            throw new BusinessRuleViolationException("Failed to create upload directory: " + e.getMessage());
        }

        // Generate unique stored filename
        String originalFilename = StringUtils.getFilename(file.getOriginalFilename());
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        String storedFilename = UUID.randomUUID() + extension;
        Path targetPath = employeeDir.resolve(storedFilename);

        // Save file to disk
        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessRuleViolationException("Failed to save uploaded file: " + e.getMessage());
        }

        // Save metadata to database
        EmployeeDocument document = EmployeeDocument.builder()
            .employeeId(employeeId)
            .documentType(documentType.toUpperCase())
            .documentName(documentName != null ? documentName : originalFilename)
            .originalFilename(originalFilename)
            .storedFilename(storedFilename)
            .filePath(targetPath.toString())
            .fileSize(file.getSize())
            .mimeType(file.getContentType())
            .description(description)
            .uploadedBy(uploadedBy)
            .uploadedAt(LocalDateTime.now())
            .build();

        document = documentRepository.save(document);
        log.info("Document uploaded: id={}, employeeId={}, type={}, file={}",
            document.getId(), employeeId, documentType, storedFilename);

        return toResponse(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocuments(Long employeeId) {
        return documentRepository.findByEmployeeIdOrderByUploadedAtDesc(employeeId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(Long employeeId, Long documentId) {
        EmployeeDocument document = documentRepository.findById(documentId)
            .orElseThrow(() -> new EntityNotFoundException("Document", documentId));

        if (!document.getEmployeeId().equals(employeeId)) {
            throw new BusinessRuleViolationException("Document does not belong to this employee");
        }
        return toResponse(document);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadDocument(Long employeeId, Long documentId) {
        EmployeeDocument document = documentRepository.findById(documentId)
            .orElseThrow(() -> new EntityNotFoundException("Document", documentId));

        if (!document.getEmployeeId().equals(employeeId)) {
            throw new BusinessRuleViolationException("Document does not belong to this employee");
        }

        Path filePath = Paths.get(document.getFilePath());
        if (!Files.exists(filePath)) {
            throw new EntityNotFoundException("Document file", document.getStoredFilename());
        }

        return new FileSystemResource(filePath);
    }

    @Override
    public void deleteDocument(Long employeeId, Long documentId) {
        EmployeeDocument document = documentRepository.findById(documentId)
            .orElseThrow(() -> new EntityNotFoundException("Document", documentId));

        if (!document.getEmployeeId().equals(employeeId)) {
            throw new BusinessRuleViolationException("Document does not belong to this employee");
        }

        // Delete file from disk
        Path filePath = Paths.get(document.getFilePath());
        try {
            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }
        } catch (IOException e) {
            log.warn("Failed to delete file from disk: {}", filePath, e);
        }

        // Delete from database
        documentRepository.delete(document);
        log.info("Document deleted: id={}, employeeId={}", documentId, employeeId);
    }

    private DocumentResponse toResponse(EmployeeDocument doc) {
        return DocumentResponse.builder()
            .id(doc.getId())
            .employeeId(doc.getEmployeeId())
            .documentType(doc.getDocumentType())
            .documentName(doc.getDocumentName())
            .originalFilename(doc.getOriginalFilename())
            .fileSize(doc.getFileSize())
            .mimeType(doc.getMimeType())
            .description(doc.getDescription())
            .uploadedBy(doc.getUploadedBy())
            .uploadedAt(doc.getUploadedAt())
            .build();
    }
}
