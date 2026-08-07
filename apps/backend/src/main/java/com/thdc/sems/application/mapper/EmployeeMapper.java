package com.thdc.sems.application.mapper;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.domain.employee.model.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * MapStruct mapper for Employee entity and DTOs.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EmployeeMapper {

    @Mapping(target = "fullName", expression = "java(entity.getFullName())")
    @Mapping(target = "gender", expression = "java(entity.getGender() != null ? entity.getGender().name() : null)")
    @Mapping(target = "status", expression = "java(entity.getStatus() != null ? entity.getStatus().name() : null)")
    @Mapping(target = "employmentType", expression = "java(entity.getEmploymentType() != null ? entity.getEmploymentType().name() : null)")
    EmployeeResponse toResponse(Employee entity);

    List<EmployeeResponse> toResponseList(List<Employee> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "gender", source = "gender", qualifiedByName = "stringToGender")
    @Mapping(target = "employmentType", source = "employmentType", qualifiedByName = "stringToEmploymentType")
    Employee toEntity(EmployeeCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "gender", source = "gender", qualifiedByName = "stringToGender")
    @Mapping(target = "employmentType", source = "employmentType", qualifiedByName = "stringToEmploymentType")
    void updateEntityFromRequest(EmployeeCreateRequest request, @MappingTarget Employee entity);

    @Named("stringToGender")
    default Employee.Gender stringToGender(String gender) {
        if (gender == null) return null;
        return Employee.Gender.valueOf(gender.toUpperCase());
    }

    @Named("stringToEmploymentType")
    default Employee.EmploymentType stringToEmploymentType(String employmentType) {
        if (employmentType == null) return null;
        return Employee.EmploymentType.valueOf(employmentType.toUpperCase());
    }
}
