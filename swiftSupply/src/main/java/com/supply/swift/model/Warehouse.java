package com.supply.swift.model;

import jakarta.persistence.*;

@Entity
@Table(name = "WAREHOUSE")
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WarehouseID")
    private Integer warehouseId;

    @Column(name = "WarehouseName", nullable = false)
    private String warehouseName;

    @Column(name = "Location", nullable = false)
    private String location;

    @Column(name = "Capacity", nullable = false)
    private Integer capacity;

    public Warehouse() {}

    public Warehouse(String warehouseName, String location, Integer capacity) {
        this.warehouseName = warehouseName;
        this.location = location;
        this.capacity = capacity;
    }

    public Integer getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Integer warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }
}
