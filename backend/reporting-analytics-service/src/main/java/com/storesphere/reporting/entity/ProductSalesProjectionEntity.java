package com.storesphere.reporting.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "product_sales_projections")
public class ProductSalesProjectionEntity extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "units_sold", nullable = false, precision = 19, scale = 3)
    private BigDecimal unitsSold = BigDecimal.ZERO;

    @Column(name = "total_revenue", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getUnitsSold() { return unitsSold; }
    public void setUnitsSold(BigDecimal unitsSold) { this.unitsSold = unitsSold; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
}
