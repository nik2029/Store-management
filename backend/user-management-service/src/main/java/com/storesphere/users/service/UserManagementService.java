package com.storesphere.users.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.Permission;
import com.storesphere.common.security.StoreSphereRole;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.users.dto.UserDtos.*;
import com.storesphere.users.entity.RoleEntity;
import com.storesphere.users.entity.UserProfileEntity;
import com.storesphere.users.entity.UserStoreAssignmentEntity;
import com.storesphere.users.repository.RoleRepository;
import com.storesphere.users.repository.UserProfileRepository;
import com.storesphere.users.repository.UserStoreAssignmentRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UserManagementService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "fullName", "email", "primaryRole");

    private final UserProfileRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserStoreAssignmentRepository assignmentRepository;

    public UserManagementService(
            UserProfileRepository userRepository,
            RoleRepository roleRepository,
            UserStoreAssignmentRepository assignmentRepository
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @PostConstruct
    @Transactional
    public void seedDefaultRoles() {
        for (StoreSphereRole role : StoreSphereRole.values()) {
            if (roleRepository.findByCodeIgnoreCase(role.name()).isEmpty()) {
                RoleEntity entity = new RoleEntity();
                entity.setCode(role.name());
                entity.setName(role.name().replace('_', ' '));
                entity.setDescription("Built-in StoreSphere role: " + role.name());
                entity.setPermissionsCsv(role == StoreSphereRole.SUPER_ADMIN
                        ? String.join(",", Arrays.stream(Permission.values()).map(Enum::name).toList())
                        : "STORE_READ,PRODUCT_READ");
                entity.setSystemRole(true);
                roleRepository.save(entity);
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return userRepository.findAllByDeletedAtIsNull(pageable).map(this::toUserResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        UserProfileEntity user = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
        return toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile(UUID authUserId) {
        UserProfileEntity user = userRepository.findByAuthUserIdAndDeletedAtIsNull(authUserId)
                .orElseThrow(() -> ResourceNotFoundException.of("UserProfile", authUserId));
        return toUserResponse(user);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req) {
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(req.email())) {
            throw new ConflictException("USER_EMAIL_EXISTS", "User email already exists.");
        }
        UserProfileEntity entity = new UserProfileEntity();
        entity.setAuthUserId(req.authUserId());
        entity.setOrganizationId(req.organizationId());
        entity.setEmployeeCode(req.employeeCode());
        entity.setFullName(req.fullName().trim());
        entity.setEmail(req.email().trim().toLowerCase());
        entity.setPhone(req.phone());
        entity.setPrimaryRole(req.primaryRole());
        entity = userRepository.save(entity);

        if (req.storeAssignments() != null && !req.storeAssignments().isEmpty()) {
            replaceAssignments(entity.getId(), req.storeAssignments());
        }
        return toUserResponse(entity);
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest req) {
        UserProfileEntity entity = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
        if (req.fullName() != null && !req.fullName().isBlank()) entity.setFullName(req.fullName().trim());
        if (req.phone() != null) entity.setPhone(req.phone());
        if (req.primaryRole() != null) entity.setPrimaryRole(req.primaryRole());
        if (req.status() != null && !req.status().isBlank()) entity.setStatus(req.status());
        return toUserResponse(userRepository.save(entity));
    }

    @Transactional
    public UserResponse assignStores(UUID userId, AssignStoresRequest req) {
        UserProfileEntity entity = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        replaceAssignments(userId, req.assignments());
        return toUserResponse(entity);
    }

    @Transactional
    public void softDeleteUser(UUID id) {
        UserProfileEntity entity = userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
        UUID actor = UserContextHolder.get().map(c -> c.userId()).orElse(null);
        entity.markDeleted(actor);
        userRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAll().stream().map(this::toRoleResponse).toList();
    }

    @Transactional
    public RoleResponse updateRolePermissions(String roleCode, UpdateRolePermissionsRequest req) {
        RoleEntity role = roleRepository.findByCodeIgnoreCase(roleCode)
                .orElseThrow(() -> ResourceNotFoundException.of("Role", roleCode));
        role.setPermissionsCsv(String.join(",", req.permissions()));
        return toRoleResponse(roleRepository.save(role));
    }

    private void replaceAssignments(UUID userId, List<StoreAssignmentDto> assignments) {
        assignmentRepository.deleteAllByUserId(userId);
        assignmentRepository.flush();
        for (StoreAssignmentDto dto : assignments) {
            UserStoreAssignmentEntity row = new UserStoreAssignmentEntity();
            row.setUserId(userId);
            row.setStoreId(dto.storeId());
            row.setRoleCode(dto.roleCode());
            row.setPrimaryStore(dto.primaryStore());
            assignmentRepository.save(row);
        }
    }

    private UserResponse toUserResponse(UserProfileEntity u) {
        List<StoreAssignmentDto> stores = assignmentRepository.findAllByUserId(u.getId())
                .stream()
                .map(a -> new StoreAssignmentDto(a.getStoreId(), a.getRoleCode(), a.isPrimaryStore()))
                .toList();
        return new UserResponse(
                u.getId(), u.getAuthUserId(), u.getOrganizationId(),
                u.getEmployeeCode(), u.getFullName(), u.getEmail(),
                u.getPhone(), u.getPrimaryRole(), u.getStatus(), stores
        );
    }

    private RoleResponse toRoleResponse(RoleEntity r) {
        List<String> perms = r.getPermissionsCsv().isBlank()
                ? List.of()
                : Arrays.stream(r.getPermissionsCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new RoleResponse(r.getId(), r.getCode(), r.getName(), r.getDescription(), perms, r.isSystemRole());
    }
}
