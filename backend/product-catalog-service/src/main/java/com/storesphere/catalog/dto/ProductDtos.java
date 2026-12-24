package com.storesphere.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {}

    public record VariantRequest(
            String sku,
            String barcode,
            String size,
            String color,
            String unitCode,
            @NotNull @DecimalMin("0.00") BigDecimal costPrice,
            @NotNull @DecimalMin("0.00") BigDecimal retailPrice,
            @NotNull @DecimalMin("0.00") BigDecimal wholesalePrice,
            Integer lowStockThreshold
    ) {}

    public record CreateProductRequest(
            UUID categoryId,
            String brandName,
            @NotBlank String name,
            String description,
            String hsnCode,
            BigDecimal gstRate,
            Boolean taxInclusive,
            Boolean batchTracked,
            Boolean serialTracked,
            Boolean expiryTracked,
            @NotEmpty @Valid List<VariantRequest> variants
    ) {}

    public record UpdateProductRequest(
            UUID categoryId,
            String brandName,
            String name,
            String description,
            String hsnCode,
            BigDecimal gstRate,
            Boolean taxInclusive,
            Boolean batchTracked,
            Boolean serialTracked,
            Boolean expiryTracked,
            String status
    ) {}

    public record StorePriceOverrideRequest(
            @NotNull UUID storeId,
            @NotNull @DecimalMin("0.00") BigDecimal retailPrice,
            @NotNull @DecimalMin("0.00") BigDecimal wholesalePrice
    ) {}

    public record VariantResponse(
            UUID id,
            String sku,
            String barcode,
            String size,
            String color,
            String unitCode,
            BigDecimal costPrice,
            BigDecimal retailPrice,
            BigDecimal wholesalePrice,
            int lowStockThreshold
    ) {}

    public record ProductImageResponse(
            UUID id,
            UUID productId,
            UUID variantId,
            String s3Key,
            String url,
            String contentType,
            long fileSizeBytes,
            boolean primaryImage
    ) {}

    public record ProductResponse(
            UUID id,
            UUID categoryId,
            String brandName,
            String name,
            String slug,
            String description,
            String hsnCode,
            BigDecimal gstRate,
            boolean taxInclusive,
            boolean batchTracked,
            boolean serialTracked,
            boolean expiryTracked,
            String status,
            List<VariantResponse> variants,
            List<ProductImageResponse> images
    ) {}

    public record BulkImportSummary(int importedCount, int skippedCount) {}
}
