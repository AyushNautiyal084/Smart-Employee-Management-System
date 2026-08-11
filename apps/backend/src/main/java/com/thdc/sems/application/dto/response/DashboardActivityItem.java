package com.thdc.sems.application.dto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardActivityItem {

    private Long id;
    private String action;
    private String description;
    private String module;
    private String userName;
    private LocalDateTime timestamp;
    private String iconName;
    private String color;
}
