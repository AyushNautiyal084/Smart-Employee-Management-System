package com.thdc.sems.domain.user.repository;

import com.thdc.sems.domain.user.model.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Permission entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {

    /**
     * Finds a permission by name.
     *
     * @param name the permission name
     * @return Optional containing the permission
     */
    Optional<Permission> findByName(String name);

    /**
     * Finds permissions by resource name.
     *
     * @param resourceName the resource name
     * @return List of permissions for the resource
     */
    List<Permission> findByResourceName(String resourceName);

    /**
     * Checks if a permission name exists.
     *
     * @param name the permission name
     * @return true if permission exists
     */
    boolean existsByName(String name);
}
