package com.thdc.sems.domain.employee.model;

import com.thdc.sems.domain.common.model.SoftDeletable;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Employee entity representing employees in the organization.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "employees", indexes = {
    @Index(name = "idx_employee_code", columnList = "employee_code", unique = true),
    @Index(name = "idx_employee_email", columnList = "email", unique = true),
    @Index(name = "idx_employee_department", columnList = "department_id"),
    @Index(name = "idx_employee_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Employee extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(length = 100)
    private String middleName;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(name = "alternate_phone", length = 20)
    private String alternatePhone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @Column(length = 500)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 20)
    private String pincode;

    @Column(length = 100)
    private String country;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "designation_id")
    private Long designationId;

    @Column(name = "reporting_manager_id")
    private Long reportingManagerId;

    @Column(name = "date_of_joining", nullable = false)
    private LocalDate dateOfJoining;

    @Column(name = "date_of_leaving")
    private LocalDate dateOfLeaving;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", length = 20)
    private EmploymentType employmentType;

    @Column(name = "probation_end_date")
    private LocalDate probationEndDate;

    @Column(name = "confirmation_date")
    private LocalDate confirmationDate;

    @Column(name = "pan_number", length = 10)
    private String panNumber;

    @Column(name = "aadhaar_number", length = 12)
    private String aadhaarNumber;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "bank_account_number", length = 30)
    private String bankAccountNumber;

    @Column(name = "bank_ifsc_code", length = 15)
    private String bankIfscCode;

    @Column(name = "pf_account_number", length = 30)
    private String pfAccountNumber;

    @Column(name = "uan_number", length = 20)
    private String uanNumber;

    @Column(name = "basic_salary", precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "face_embedding_id", length = 100)
    private String faceEmbeddingId;

    @Column(name = "face_registered", nullable = false)
    @Builder.Default
    private Boolean faceRegistered = false;

    @Column(name = "face_registered_at")
    private LocalDateTime faceRegisteredAt;

    @Column(length = 1000)
    private String qualifications;

    @Column(length = 500)
    private String skills;

    @Column(name = "emergency_contact_name", length = 100)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    @Column(name = "emergency_contact_relation", length = 50)
    private String emergencyContactRelation;

    /**
     * Gets the full name of the employee.
     *
     * @return full name
     */
    public String getFullName() {
        StringBuilder name = new StringBuilder(firstName);
        if (middleName != null && !middleName.isEmpty()) {
            name.append(" ").append(middleName);
        }
        name.append(" ").append(lastName);
        return name.toString();
    }

    /**
     * Checks if employee is active.
     *
     * @return true if employee is active
     */
    public boolean isActive() {
        return status == EmployeeStatus.ACTIVE && !deleted;
    }

    /**
     * Employment status enumeration.
     */
    public enum EmployeeStatus {
        ACTIVE, INACTIVE, ON_LEAVE, SUSPENDED, TERMINATED, RESIGNED
    }

    /**
     * Employment type enumeration.
     */
    public enum EmploymentType {
        PERMANENT, CONTRACT, TEMPORARY, INTERN, CONSULTANT
    }

    /**
     * Gender enumeration.
     */
    public enum Gender {
        MALE, FEMALE, OTHER
    }
}
