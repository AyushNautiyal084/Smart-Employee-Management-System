package com.thdc.sems.domain.user.repository;

import com.thdc.sems.domain.user.model.Role;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Role entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * Finds a role by name.
     *
     * @param name the role name
     * @return Optional containing the role
     */
    @Cacheable(value = "roles", key = "#name")
    Optional<Role> findByName(String name);

    /**
     * Finds all active roles.
     *
     * @return List of active roles
     */
    @Query("SELECT r FROM Role r WHERE r.active = true")
    List<Role> findAllActive();

    /**
     * Checks if a role name exists.
     *
     * @param name the role name
     * @return true if role exists
     */
    boolean existsByName(String name);
}
