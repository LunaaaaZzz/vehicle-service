package com.luna.vehicleservice.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Locale;

@Entity
@Table(name = "vehicle",
        uniqueConstraints = @UniqueConstraint(name = "uk_vehicle_vin", columnNames = "vin"))
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String vin;

    @Column(nullable = false)
    private String manufacturerName;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Integer horsePower;

    @Column(nullable = false)
    private String modelName;

    @Column(nullable = false)
    private Integer modelYear;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    @Column(nullable = false)
    private String fuelType;

    // Always store VIN in uppercase
    @PrePersist
    @PreUpdate
    private void normalizeVin() {
        if (vin != null) {
            vin = vin.trim().toUpperCase(Locale.ROOT);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVin() {
        return vin;
    }

    public void setVin(String vin) {
        this.vin = vin;
    }

    public String getManufacturerName() {
        return manufacturerName;
    }

    public void setManufacturerName(String manufacturerName) {
        this.manufacturerName = manufacturerName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getHorsePower() {
        return horsePower;
    }

    public void setHorsePower(Integer horsePower) {
        this.horsePower = horsePower;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Integer getModelYear() {
        return modelYear;
    }

    public void setModelYear(Integer modelYear) {
        this.modelYear = modelYear;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
    }
}