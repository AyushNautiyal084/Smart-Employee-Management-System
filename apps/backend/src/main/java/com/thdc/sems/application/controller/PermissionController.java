package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.domain.user.model.Permission;
import com.thdc.sems.domain.user.repository.PermissionRepository;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Permission management (read-only for most users).
 */
@Tag(name = "Permissions", description = "API endpoints for permission management")
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionRepository permissionRepository;

    @Operation(summary = "List all permissions")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<List<Permission>>> listPermissions() {
        List<Permission> permissions = permissionRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success(permissions));
    }

    @Operation(summary = "Get permission by name")
    @GetMapping("/{name}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<Permission>> getPermission(@PathVariable String name) {
        Permission permission = permissionRepository.findByName(name)
            .orElseThrow(() -> new EntityNotFoundException("Permission", name));
        return ResponseEntity.ok(ApiResponse.success(permission));
    }
}
