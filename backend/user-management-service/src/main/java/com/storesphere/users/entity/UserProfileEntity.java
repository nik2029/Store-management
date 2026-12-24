package com.storesphere.users.entity;

import com.storesphere.common.persistence.SoftDeletableEntity;
import com.storesphere.common.security.StoreSphereRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "user_profiles")
public class UserProfileEntity extends SoftDeletableEntity {

    @Column(name = "auth_user_id", nullable = false, unique = true)
    private UUID authUserId;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "employee_code", unique = true, length = 40)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_role", nullable = false, length = 40)
    private StoreSphereRole primaryRole = StoreSphereRole.CUSTOMER;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    public UUID getAuthUserId() { return authUserId; }
    public void setAuthUserId(UUID authUserId) { this.authUserId = authUserId; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public StoreSphereRole getPrimaryRole() { return primaryRole; }
    public void setPrimaryRole(StoreSphereRole primaryRole) { this.primaryRole = primaryRole; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
