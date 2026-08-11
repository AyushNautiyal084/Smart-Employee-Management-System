package com.thdc.sems.domain.employee.repository;

import com.thdc.sems.domain.employee.model.EmployeeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for EmployeeDocument entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {

    /**
     * Finds all documents for a given employee, ordered by upload time descending.
     *
     * @param employeeId the employee ID
     * @return list of documents
     */
    List<EmployeeDocument> findByEmployeeIdOrderByUploadedAtDesc(Long employeeId);

    /**
     * Finds documents by employee ID and document type.
     *
     * @param employeeId   the employee ID
     * @param documentType the document type
     * @return list of documents
     */
    List<EmployeeDocument> findByEmployeeIdAndDocumentType(Long employeeId, String documentType);

    /**
     * Counts documents for a given employee.
     *
     * @param employeeId the employee ID
     * @return number of documents
     */
    long countByEmployeeId(Long employeeId);

    /**
     * Deletes all documents for a given employee.
     *
     * @param employeeId the employee ID
     */
    void deleteByEmployeeId(Long employeeId);
}
