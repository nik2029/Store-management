package com.storesphere.users.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class RoleEntity extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 400)
    private String description;

    @Column(name = "permissions_csv", nullable = false, length = 2000)
    private String permissionsCsv = "";

    @Column(name = "system_role", nullable = false)
    private boolean systemRole = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPermissionsCsv() { return permissionsCsv; }
    public void setPermissionsCsv(String permissionsCsv) { this.permissionsCsv = permissionsCsv; }
    public boolean isSystemRole() { return systemRole; }
    public void setSystemRole(boolean systemRole) { this.systemRole = systemRole; }
}
