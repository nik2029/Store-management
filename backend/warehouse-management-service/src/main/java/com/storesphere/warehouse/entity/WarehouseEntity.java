package com.storesphere.warehouse.entity;

import com.storesphere.common.persistence.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "warehouses")
public class WarehouseEntity extends SoftDeletableEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(name = "state_code", nullable = false, length = 2)
    private String stateCode;

    @Column(name = "capacity_units", nullable = false)
    private int capacityUnits;

    @Column(name = "occupied_units", nullable = false)
    private int occupiedUnits = 0;

    @Column(nullable = false)
    private boolean active = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }
    public int getCapacityUnits() { return capacityUnits; }
    public void setCapacityUnits(int capacityUnits) { this.capacityUnits = capacityUnits; }
    public int getOccupiedUnits() { return occupiedUnits; }
    public void setOccupiedUnits(int occupiedUnits) { this.occupiedUnits = occupiedUnits; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
