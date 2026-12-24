package com.storesphere.users.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.common.security.Permission;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.users.dto.UserDtos.*;
import com.storesphere.users.service.UserManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class UserManagementController {

    private final UserManagementService userService;

    public UserManagementController(UserManagementService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public PagedResponse<UserResponse> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(userService.listUsers(page, size, sort));
    }

    @GetMapping("/users/me")
    public ApiResponse<UserResponse> currentProfile() {
        UUID userId = UserContextHolder.requireCurrent().userId();
        return ApiResponse.ok(userService.getCurrentUserProfile(userId));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<UserResponse> getUser(@PathVariable UUID id) {
        return ApiResponse.ok(userService.getUser(id));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER')")
    public ApiResponse<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userService.createUser(request));
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER')")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return ApiResponse.ok(userService.updateUser(id, request));
    }

    @PutMapping("/users/{id}/stores")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER')")
    public ApiResponse<UserResponse> assignStores(
            @PathVariable UUID id,
            @Valid @RequestBody AssignStoresRequest request
    ) {
        return ApiResponse.ok(userService.assignStores(id, request));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN')")
    public ApiResponse<Void> deleteUser(@PathVariable UUID id) {
        userService.softDeleteUser(id);
        return ApiResponse.accepted("User archived.");
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER')")
    public ApiResponse<List<RoleResponse>> listRoles() {
        return ApiResponse.ok(userService.listRoles());
    }

    @PutMapping("/roles/{code}/permissions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<RoleResponse> updateRolePermissions(
            @PathVariable String code,
            @Valid @RequestBody UpdateRolePermissionsRequest request
    ) {
        return ApiResponse.ok(userService.updateRolePermissions(code, request));
    }

    @GetMapping("/permissions")
    public ApiResponse<List<String>> listPermissions() {
        return ApiResponse.ok(Arrays.stream(Permission.values()).map(Enum::name).toList());
    }
}
