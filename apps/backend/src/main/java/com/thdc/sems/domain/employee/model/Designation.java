package com.thdc.sems.domain.employee.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.math.BigDecimal;

/**
 * Designation entity representing job titles/positions.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "designations", indexes = {
    @Index(name = "idx_designation_code", columnList = "designation_code", unique = true),
    @Index(name = "idx_designation_name", columnList = "name", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Designation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "designation_code", nullable = false, unique = true, length = 20)
    private String designationCode;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "grade", length = 20)
    private String grade;

    @Column(name = "level")
    private Integer level;

    @Column(name = "min_salary", precision = 12, scale = 2)
    private BigDecimal minSalary;

    @Column(name = "max_salary", precision = 12, scale = 2)
    private BigDecimal maxSalary;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "is_managerial")
    @Builder.Default
    private Boolean isManagerial = false;
}
