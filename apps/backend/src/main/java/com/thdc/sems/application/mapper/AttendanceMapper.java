package com.thdc.sems.application.mapper;

import com.thdc.sems.application.dto.response.AttendanceResponse;
import com.thdc.sems.domain.attendance.model.Attendance;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * MapStruct mapper for Attendance entity and DTOs.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AttendanceMapper {

    @Mapping(target = "employeeId", source = "entity.employeeId")
    @Mapping(target = "employeeName", source = "employeeName")
    @Mapping(target = "employeeCode", source = "employeeCode")
    @Mapping(target = "departmentName", source = "departmentName")
    @Mapping(target = "date", source = "entity.attendanceDate")
    @Mapping(target = "status", expression = "java(entity.getStatus() != null ? entity.getStatus().name() : null)")
    @Mapping(target = "isLate", expression = "java(Boolean.TRUE.equals(entity.getIsLate()))")
    @Mapping(target = "workingHours", expression = "java(entity.getWorkingHours() != null ? java.math.BigDecimal.valueOf(entity.getWorkingHours()) : null)")
    AttendanceResponse toResponse(Attendance entity,
                                  String employeeName,
                                  String departmentName,
                                  String employeeCode);
}
