package com.thdc.sems.domain.employee.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDateTime;

/**
 * Department entity representing organizational departments.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "departments", indexes = {
    @Index(name = "idx_department_code", columnList = "department_code", unique = true),
    @Index(name = "idx_department_name", columnList = "name", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "department_code", nullable = false, unique = true, length = 20)
    private String departmentCode;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "parent_department_id")
    private Long parentDepartmentId;

    @Column(name = "department_head_id")
    private Long departmentHeadId;

    @Column(name = "location", length = 100)
    private String location;

    @Column(name = "cost_center", length = 20)
    private String costCenter;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "employee_count")
    @Builder.Default
    private Integer employeeCount = 0;

    /**
     * Increments employee count.
     */
    public void incrementEmployeeCount() {
        this.employeeCount++;
    }

    /**
     * Decrements employee count.
     */
    public void decrementEmployeeCount() {
        if (this.employeeCount > 0) {
            this.employeeCount--;
        }
    }
}
