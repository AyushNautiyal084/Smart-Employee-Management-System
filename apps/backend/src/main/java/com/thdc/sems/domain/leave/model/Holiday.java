package com.thdc.sems.domain.leave.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDate;

/**
 * Holiday entity for managing company-wide holidays.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "holidays", indexes = {
    @Index(name = "idx_holidays_year", columnList = "year"),
    @Index(name = "idx_holidays_date", columnList = "holiday_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Holiday extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "holiday_date", nullable = false, unique = true)
    private LocalDate holidayDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "holiday_type", nullable = false, length = 50)
    @Builder.Default
    private HolidayType holidayType = HolidayType.PUBLIC;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_recurring")
    @Builder.Default
    private Boolean isRecurring = false;

    @Column(nullable = false)
    private Integer year;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    /**
     * Holiday type enumeration.
     */
    public enum HolidayType {
        PUBLIC, NATIONAL, REGIONAL, OPTIONAL
    }
}
