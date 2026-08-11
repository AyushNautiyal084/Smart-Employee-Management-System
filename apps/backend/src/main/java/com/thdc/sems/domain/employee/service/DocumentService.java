package com.thdc.sems.domain.employee.service;

import com.thdc.sems.application.dto.response.DocumentResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service interface for Employee Document operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface DocumentService {

    /**
     * Uploads a document for an employee.
     *
     * @param employeeId   the employee ID
     * @param file         the multipart file
     * @param documentType the document type (e.g. RESUME, ID_PROOF)
     * @param documentName optional display name (uses original filename if null)
     * @param description  optional description
     * @param uploadedBy   the username of the uploader
     * @return the created document response
     */
    DocumentResponse uploadDocument(Long employeeId, MultipartFile file,
                                    String documentType, String documentName,
                                    String description, String uploadedBy);

    /**
     * Lists all documents for an employee.
     *
     * @param employeeId the employee ID
     * @return list of document responses
     */
    List<DocumentResponse> getDocuments(Long employeeId);

    /**
     * Gets a specific document metadata by ID.
     *
     * @param employeeId the employee ID
     * @param documentId the document ID
     * @return the document response
     */
    DocumentResponse getDocumentById(Long employeeId, Long documentId);

    /**
     * Returns a Spring Resource for file download.
     *
     * @param employeeId the employee ID
     * @param documentId the document ID
     * @return the file as a Resource
     */
    Resource downloadDocument(Long employeeId, Long documentId);

    /**
     * Deletes a document and its stored file.
     *
     * @param employeeId the employee ID
     * @param documentId the document ID
     */
    void deleteDocument(Long employeeId, Long documentId);
}
