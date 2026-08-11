package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.domain.user.model.Role;
import com.thdc.sems.domain.user.repository.RoleRepository;
import com.thdc.sems.domain.user.repository.PermissionRepository;
import com.thdc.sems.domain.common.exception.DuplicateEntityException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

/**
 * REST Controller for Role management.
 */
@Tag(name = "Roles", description = "API endpoints for role management (ADMIN)")
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Operation(summary = "List all roles")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<List<Role>>> listRoles() {
        List<Role> roles = roleRepository.findAllActive();
        return ResponseEntity.ok(ApiResponse.success(roles));
    }

    @Operation(summary = "Get role by name")
    @GetMapping("/{name}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<Role>> getRole(@PathVariable String name) {
        Role role = roleRepository.findByName(name)
            .orElseThrow(() -> new EntityNotFoundException("Role", name));
        return ResponseEntity.ok(ApiResponse.success(role));
    }

    @Operation(summary = "Create a new role")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Role>> createRole(@RequestBody RoleCreateRequest request) {
        if (roleRepository.existsByName(request.name())) {
            throw new DuplicateEntityException("Role", "name", request.name());
        }

        Role role = Role.builder()
            .name(request.name())
            .description(request.description())
            .active(true)
            .build();

        if (request.permissionNames() != null && !request.permissionNames().isEmpty()) {
            Set<com.thdc.sems.domain.user.model.Permission> permissions =
                new java.util.HashSet<>(permissionRepository.findAllById(
                    request.permissionNames().stream()
                        .map(name -> permissionRepository.findByName(name)
                            .orElse(null))
                        .filter(java.util.Objects::nonNull)
                        .map(com.thdc.sems.domain.user.model.Permission::getId)
                        .toList()
                ));
            role.setPermissions(permissions);
        }

        Role saved = roleRepository.save(role);
        return ResponseEntity.ok(ApiResponse.success("Role created successfully", saved));
    }

    @Operation(summary = "Update a role")
    @PutMapping("/{name}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Role>> updateRole(
            @PathVariable String name, @RequestBody RoleUpdateRequest request) {
        Role role = roleRepository.findByName(name)
            .orElseThrow(() -> new EntityNotFoundException("Role", name));

        if (request.description() != null) {
            role.setDescription(request.description());
        }
        if (request.active() != null) {
            role.setActive(request.active());
        }

        Role saved = roleRepository.save(role);
        return ResponseEntity.ok(ApiResponse.success("Role updated successfully", saved));
    }

    // Inline DTOs
    public record RoleCreateRequest(String name, String description, List<String> permissionNames) {}
    public record RoleUpdateRequest(String description, Boolean active) {}
}
