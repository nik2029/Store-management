package com.storesphere.categories.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "units")
public class UnitEntity extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false)
    private boolean allowFractional = false;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isAllowFractional() { return allowFractional; }
    public void setAllowFractional(boolean allowFractional) { this.allowFractional = allowFractional; }
}
