package com.thdc.sems.domain.user.repository;

import com.thdc.sems.domain.user.model.User;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for User entity.
 * Provides data access operations with caching support.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by username with roles and permissions.
     *
     * @param username the username to search for
     * @return Optional containing the user with roles and permissions
     */
    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    @Cacheable(value = "users", key = "#username")
    Optional<User> findByUsername(String username);

    /**
     * Finds a user by email.
     *
     * @param email the email to search for
     * @return Optional containing the user
     */
    Optional<User> findByEmail(String email);

    /**
     * Finds a user by employee ID.
     *
     * @param employeeId the employee ID
     * @return Optional containing the user
     */
    Optional<User> findByEmployeeId(Long employeeId);

    /**
     * Checks if a username exists.
     *
     * @param username the username to check
     * @return true if username exists
     */
    boolean existsByUsername(String username);

    /**
     * Checks if an email exists.
     *
     * @param email the email to check
     * @return true if email exists
     */
    boolean existsByEmail(String email);

    /**
     * Finds all active users.
     *
     * @param pageable pagination information
     * @return Page of active users
     */
    Page<User> findByEnabledTrueAndDeletedFalse(Pageable pageable);

    /**
     * Finds users by role name.
     *
     * @param roleName the role name
     * @param pageable pagination information
     * @return Page of users with the specified role
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.deleted = false")
    Page<User> findByRoleName(@Param("roleName") String roleName, Pageable pageable);

    /**
     * Counts active users.
     *
     * @return count of active users
     */
    long countByEnabledTrueAndDeletedFalse();
}
