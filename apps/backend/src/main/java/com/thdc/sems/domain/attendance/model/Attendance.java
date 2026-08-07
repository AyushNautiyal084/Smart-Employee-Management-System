package com.thdc.sems.domain.attendance.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Attendance entity for tracking employee attendance.
 * Supports biometric and face recognition check-in/out.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "attendance", indexes = {
    @Index(name = "idx_attendance_employee_date", columnList = "employee_id, attendance_date", unique = true),
    @Index(name = "idx_attendance_date", columnList = "attendance_date"),
    @Index(name = "idx_attendance_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Attendance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in_time")
    private LocalTime checkInTime;

    @Column(name = "check_out_time")
    private LocalTime checkOutTime;

    @Column(name = "check_in_method", length = 20)
    private String checkInMethod;

    @Column(name = "check_out_method", length = 20)
    private String checkOutMethod;

    @Column(name = "check_in_location", length = 200)
    private String checkInLocation;

    @Column(name = "check_out_location", length = 200)
    private String checkOutLocation;

    @Column(name = "check_in_latitude")
    private Double checkInLatitude;

    @Column(name = "check_in_longitude")
    private Double checkInLongitude;

    @Column(name = "check_out_latitude")
    private Double checkOutLatitude;

    @Column(name = "check_out_longitude")
    private Double checkOutLongitude;

    @Column(name = "check_in_photo_url", length = 500)
    private String checkInPhotoUrl;

    @Column(name = "check_out_photo_url", length = 500)
    private String checkOutPhotoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private AttendanceStatus status = AttendanceStatus.ABSENT;

    @Column(name = "working_hours")
    private Double workingHours;

    @Column(name = "overtime_hours")
    private Double overtimeHours;

    @Column(name = "is_late", nullable = false)
    @Builder.Default
    private Boolean isLate = false;

    @Column(name = "late_minutes")
    private Integer lateMinutes;

    @Column(name = "is_early_departure", nullable = false)
    @Builder.Default
    private Boolean isEarlyDeparture = false;

    @Column(name = "early_departure_minutes")
    private Integer earlyDepartureMinutes;

    @Column(name = "shift_id")
    private Long shiftId;

    @Column(name = "shift_start_time")
    private LocalTime shiftStartTime;

    @Column(name = "shift_end_time")
    private LocalTime shiftEndTime;

    @Column(name = "is_holiday")
    @Builder.Default
    private Boolean isHoliday = false;

    @Column(name = "is_weekend")
    @Builder.Default
    private Boolean isWeekend = false;

    @Column(length = 500)
    private String remarks;

    @Column(name = "is_regularized")
    @Builder.Default
    private Boolean isRegularized = false;

    @Column(name = "regularization_id")
    private Long regularizationId;

    @Column(name = "device_id", length = 100)
    private String deviceId;

    @Column(name = "face_confidence_score")
    private Double faceConfidenceScore;

    /**
     * Calculates working hours between check-in and check-out.
     *
     * @return working hours in decimal format
     */
    public Double calculateWorkingHours() {
        if (checkInTime != null && checkOutTime != null) {
            long minutes = java.time.Duration.between(checkInTime, checkOutTime).toMinutes();
            this.workingHours = minutes / 60.0;
            return this.workingHours;
        }
        return null;
    }

    /**
     * Attendance status enumeration.
     */
    public enum AttendanceStatus {
        PRESENT, ABSENT, HALF_DAY, LATE, EARLY_DEPARTURE, ON_LEAVE, HOLIDAY, WEEKEND, WORK_FROM_HOME
    }
}
