package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Employee response DTO for API responses.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeResponse {

    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String middleName;
    private String fullName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private Long departmentId;
    private String departmentName;
    private Long designationId;
    private String designationName;
    private Long reportingManagerId;
    private String reportingManagerName;
    private LocalDate dateOfJoining;
    private LocalDate dateOfLeaving;
    private String status;
    private String employmentType;
    private LocalDate probationEndDate;
    private LocalDate confirmationDate;
    private String panNumber;
    private String aadhaarNumber;
    private String bankName;
    private String bankAccountNumber;
    private String bankIfscCode;
    private BigDecimal basicSalary;
    private String photoUrl;
    private Boolean faceRegistered;
    private LocalDateTime faceRegisteredAt;
    private String qualifications;
    private String skills;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelation;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
