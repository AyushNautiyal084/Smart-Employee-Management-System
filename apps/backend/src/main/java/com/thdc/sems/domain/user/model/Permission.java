package com.thdc.sems.domain.user.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Permission entity representing granular access control.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "permissions", indexes = {
    @Index(name = "idx_permission_name", columnList = "name", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 200)
    private String description;

    @Column(name = "resource_name", length = 50)
    private String resourceName;

    @Column(name = "action", length = 20)
    private String action;

    /**
     * Creates a permission from a name string (format: RESOURCE:ACTION).
     *
     * @param name the permission name
     * @return the Permission object
     */
    public static Permission fromName(String name) {
        String[] parts = name.split(":");
        return Permission.builder()
            .name(name)
            .resourceName(parts.length > 0 ? parts[0] : null)
            .action(parts.length > 1 ? parts[1] : null)
            .build();
    }
}
