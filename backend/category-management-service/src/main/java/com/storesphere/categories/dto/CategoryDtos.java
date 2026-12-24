package com.storesphere.categories.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CategoryDtos {

    private CategoryDtos() {}

    public record CreateCategoryRequest(
            UUID parentId,
            @NotBlank String name,
            String slug,
            String hsnDefault,
            BigDecimal defaultGstRate,
            Integer displayOrder
    ) {}

    public record CreateBrandRequest(
            @NotBlank String name,
            String originCountry
    ) {}

    public record CreateUnitRequest(
            @NotBlank String code,
            @NotBlank String name,
            Boolean allowFractional
    ) {}

    public record CategoryTreeNode(
            UUID id,
            UUID parentId,
            String name,
            String slug,
            String hsnDefault,
            BigDecimal defaultGstRate,
            int displayOrder,
            boolean active,
            List<CategoryTreeNode> children
    ) {}
}
