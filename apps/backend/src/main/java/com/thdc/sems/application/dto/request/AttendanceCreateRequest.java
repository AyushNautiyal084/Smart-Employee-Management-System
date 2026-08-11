package com.thdc.sems.application.dto.request;

import java.math.BigDecimal;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceCreateRequest {

    private Long employeeId;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private String status;
    private boolean isLate;
    private Integer lateMinutes;
    private BigDecimal workingHours;
    private String remarks;
}
