package com.storesphere.users.dto;

import com.storesphere.common.security.StoreSphereRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {}

    public record CreateUserRequest(
            @NotNull UUID authUserId,
            @NotNull UUID organizationId,
            @NotBlank String fullName,
            @NotBlank @Email String email,
            String phone,
            String employeeCode,
            @NotNull StoreSphereRole primaryRole,
            List<StoreAssignmentDto> storeAssignments
    ) {}

    public record UpdateUserRequest(
            String fullName,
            String phone,
            StoreSphereRole primaryRole,
            String status
    ) {}

    public record StoreAssignmentDto(
            @NotNull UUID storeId,
            @NotBlank String roleCode,
            boolean primaryStore
    ) {}

    public record AssignStoresRequest(
            @NotEmpty List<StoreAssignmentDto> assignments
    ) {}

    public record UpdateRolePermissionsRequest(
            @NotEmpty Set<String> permissions
    ) {}

    public record UserResponse(
            UUID id,
            UUID authUserId,
            UUID organizationId,
            String employeeCode,
            String fullName,
            String email,
            String phone,
            StoreSphereRole primaryRole,
            String status,
            List<StoreAssignmentDto> storeAssignments
    ) {}

    public record RoleResponse(
            UUID id,
            String code,
            String name,
            String description,
            List<String> permissions,
            boolean systemRole
    ) {}
}
