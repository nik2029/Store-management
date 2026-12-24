package com.storesphere.catalog.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "store_product_prices", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"variant_id", "store_id"})
})
public class StoreProductPriceEntity extends BaseAuditableEntity {

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "store_retail_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal storeRetailPrice;

    @Column(name = "store_wholesale_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal storeWholesalePrice;

    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public UUID getStoreId() { return storeId; }
    public void setStoreId(UUID storeId) { this.storeId = storeId; }
    public BigDecimal getStoreRetailPrice() { return storeRetailPrice; }
    public void setStoreRetailPrice(BigDecimal storeRetailPrice) { this.storeRetailPrice = storeRetailPrice; }
    public BigDecimal getStoreWholesalePrice() { return storeWholesalePrice; }
    public void setStoreWholesalePrice(BigDecimal storeWholesalePrice) { this.storeWholesalePrice = storeWholesalePrice; }
}
