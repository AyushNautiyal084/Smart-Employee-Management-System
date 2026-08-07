package com.thdc.sems.application.mapper;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.domain.employee.model.Employee;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-08-03T10:24:15+0530",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.46.100.v20260624-0231, environment: Java 21.0.11 (Eclipse Adoptium)"
)
@Component
public class EmployeeMapperImpl implements EmployeeMapper {

    @Override
    public EmployeeResponse toResponse(Employee entity) {
        if ( entity == null ) {
            return null;
        }

        EmployeeResponse.EmployeeResponseBuilder employeeResponse = EmployeeResponse.builder();

        employeeResponse.aadhaarNumber( entity.getAadhaarNumber() );
        employeeResponse.address( entity.getAddress() );
        employeeResponse.bankAccountNumber( entity.getBankAccountNumber() );
        employeeResponse.bankIfscCode( entity.getBankIfscCode() );
        employeeResponse.bankName( entity.getBankName() );
        employeeResponse.basicSalary( entity.getBasicSalary() );
        employeeResponse.city( entity.getCity() );
        employeeResponse.confirmationDate( entity.getConfirmationDate() );
        employeeResponse.country( entity.getCountry() );
        employeeResponse.createdAt( entity.getCreatedAt() );
        employeeResponse.dateOfBirth( entity.getDateOfBirth() );
        employeeResponse.dateOfJoining( entity.getDateOfJoining() );
        employeeResponse.dateOfLeaving( entity.getDateOfLeaving() );
        employeeResponse.departmentId( entity.getDepartmentId() );
        employeeResponse.designationId( entity.getDesignationId() );
        employeeResponse.email( entity.getEmail() );
        employeeResponse.emergencyContactName( entity.getEmergencyContactName() );
        employeeResponse.emergencyContactPhone( entity.getEmergencyContactPhone() );
        employeeResponse.emergencyContactRelation( entity.getEmergencyContactRelation() );
        employeeResponse.employeeCode( entity.getEmployeeCode() );
        employeeResponse.faceRegistered( entity.getFaceRegistered() );
        employeeResponse.faceRegisteredAt( entity.getFaceRegisteredAt() );
        employeeResponse.firstName( entity.getFirstName() );
        employeeResponse.id( entity.getId() );
        employeeResponse.lastName( entity.getLastName() );
        employeeResponse.middleName( entity.getMiddleName() );
        employeeResponse.panNumber( entity.getPanNumber() );
        employeeResponse.phone( entity.getPhone() );
        employeeResponse.photoUrl( entity.getPhotoUrl() );
        employeeResponse.pincode( entity.getPincode() );
        employeeResponse.probationEndDate( entity.getProbationEndDate() );
        employeeResponse.qualifications( entity.getQualifications() );
        employeeResponse.reportingManagerId( entity.getReportingManagerId() );
        employeeResponse.skills( entity.getSkills() );
        employeeResponse.state( entity.getState() );
        employeeResponse.updatedAt( entity.getUpdatedAt() );

        employeeResponse.fullName( entity.getFullName() );
        employeeResponse.gender( entity.getGender() != null ? entity.getGender().name() : null );
        employeeResponse.status( entity.getStatus() != null ? entity.getStatus().name() : null );
        employeeResponse.employmentType( entity.getEmploymentType() != null ? entity.getEmploymentType().name() : null );

        return employeeResponse.build();
    }

    @Override
    public List<EmployeeResponse> toResponseList(List<Employee> entities) {
        if ( entities == null ) {
            return null;
        }

        List<EmployeeResponse> list = new ArrayList<EmployeeResponse>( entities.size() );
        for ( Employee employee : entities ) {
            list.add( toResponse( employee ) );
        }

        return list;
    }

    @Override
    public Employee toEntity(EmployeeCreateRequest request) {
        if ( request == null ) {
            return null;
        }

        Employee.EmployeeBuilder employee = Employee.builder();

        employee.gender( stringToGender( request.getGender() ) );
        employee.employmentType( stringToEmploymentType( request.getEmploymentType() ) );
        employee.aadhaarNumber( request.getAadhaarNumber() );
        employee.address( request.getAddress() );
        employee.bankAccountNumber( request.getBankAccountNumber() );
        employee.bankIfscCode( request.getBankIfscCode() );
        employee.bankName( request.getBankName() );
        employee.basicSalary( request.getBasicSalary() );
        employee.city( request.getCity() );
        employee.dateOfBirth( request.getDateOfBirth() );
        employee.dateOfJoining( request.getDateOfJoining() );
        employee.departmentId( request.getDepartmentId() );
        employee.designationId( request.getDesignationId() );
        employee.email( request.getEmail() );
        employee.emergencyContactName( request.getEmergencyContactName() );
        employee.emergencyContactPhone( request.getEmergencyContactPhone() );
        employee.emergencyContactRelation( request.getEmergencyContactRelation() );
        employee.employeeCode( request.getEmployeeCode() );
        employee.firstName( request.getFirstName() );
        employee.lastName( request.getLastName() );
        employee.middleName( request.getMiddleName() );
        employee.panNumber( request.getPanNumber() );
        employee.phone( request.getPhone() );
        employee.pincode( request.getPincode() );
        employee.probationEndDate( request.getProbationEndDate() );
        employee.reportingManagerId( request.getReportingManagerId() );
        employee.state( request.getState() );

        employee.status( Employee.EmployeeStatus.ACTIVE );

        return employee.build();
    }

    @Override
    public void updateEntityFromRequest(EmployeeCreateRequest request, Employee entity) {
        if ( request == null ) {
            return;
        }

        entity.setGender( stringToGender( request.getGender() ) );
        entity.setEmploymentType( stringToEmploymentType( request.getEmploymentType() ) );
        entity.setAadhaarNumber( request.getAadhaarNumber() );
        entity.setAddress( request.getAddress() );
        entity.setBankAccountNumber( request.getBankAccountNumber() );
        entity.setBankIfscCode( request.getBankIfscCode() );
        entity.setBankName( request.getBankName() );
        entity.setBasicSalary( request.getBasicSalary() );
        entity.setCity( request.getCity() );
        entity.setDateOfBirth( request.getDateOfBirth() );
        entity.setDateOfJoining( request.getDateOfJoining() );
        entity.setDepartmentId( request.getDepartmentId() );
        entity.setDesignationId( request.getDesignationId() );
        entity.setEmail( request.getEmail() );
        entity.setEmergencyContactName( request.getEmergencyContactName() );
        entity.setEmergencyContactPhone( request.getEmergencyContactPhone() );
        entity.setEmergencyContactRelation( request.getEmergencyContactRelation() );
        entity.setEmployeeCode( request.getEmployeeCode() );
        entity.setFirstName( request.getFirstName() );
        entity.setLastName( request.getLastName() );
        entity.setMiddleName( request.getMiddleName() );
        entity.setPanNumber( request.getPanNumber() );
        entity.setPhone( request.getPhone() );
        entity.setPincode( request.getPincode() );
        entity.setProbationEndDate( request.getProbationEndDate() );
        entity.setReportingManagerId( request.getReportingManagerId() );
        entity.setState( request.getState() );
    }
}
