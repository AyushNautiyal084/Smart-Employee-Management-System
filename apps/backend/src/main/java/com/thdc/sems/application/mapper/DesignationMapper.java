package com.thdc.sems.application.mapper;

import com.thdc.sems.application.dto.request.DesignationCreateRequest;
import com.thdc.sems.application.dto.response.DesignationResponse;
import com.thdc.sems.domain.employee.model.Designation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * MapStruct mapper for Designation entity and DTOs.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface DesignationMapper {

    DesignationResponse toResponse(Designation entity);

    List<DesignationResponse> toResponseList(List<Designation> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", constant = "true")
    Designation toEntity(DesignationCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntityFromRequest(DesignationCreateRequest request, @MappingTarget Designation entity);
}
