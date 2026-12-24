package com.storesphere.catalog.entity;

import com.storesphere.common.persistence.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity extends SoftDeletableEntity {

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "brand_name", length = 120)
    private String brandName;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(length = 2000)
    private String description;

    @Column(name = "hsn_code", length = 20)
    private String hsnCode;

    @Column(name = "gst_rate", precision = 5, scale = 2, nullable = false)
    private BigDecimal gstRate = new BigDecimal("18.00");

    @Column(name = "tax_inclusive", nullable = false)
    private boolean taxInclusive = true;

    @Column(name = "batch_tracked", nullable = false)
    private boolean batchTracked = false;

    @Column(name = "serial_tracked", nullable = false)
    private boolean serialTracked = false;

    @Column(name = "expiry_tracked", nullable = false)
    private boolean expiryTracked = false;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }
    public BigDecimal getGstRate() { return gstRate; }
    public void setGstRate(BigDecimal gstRate) { this.gstRate = gstRate; }
    public boolean isTaxInclusive() { return taxInclusive; }
    public void setTaxInclusive(boolean taxInclusive) { this.taxInclusive = taxInclusive; }
    public boolean isBatchTracked() { return batchTracked; }
    public void setBatchTracked(boolean batchTracked) { this.batchTracked = batchTracked; }
    public boolean isSerialTracked() { return serialTracked; }
    public void setSerialTracked(boolean serialTracked) { this.serialTracked = serialTracked; }
    public boolean isExpiryTracked() { return expiryTracked; }
    public void setExpiryTracked(boolean expiryTracked) { this.expiryTracked = expiryTracked; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
