package com.storesphere.categories.controller;

import com.storesphere.categories.dto.CategoryDtos.*;
import com.storesphere.categories.entity.BrandEntity;
import com.storesphere.categories.entity.UnitEntity;
import com.storesphere.categories.service.CategoryService;
import com.storesphere.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/categories/tree")
    public ApiResponse<List<CategoryTreeNode>> tree() {
        return ApiResponse.ok(categoryService.getCategoryTree());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<CategoryTreeNode> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return ApiResponse.ok(categoryService.createCategory(request));
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN')")
    public ApiResponse<Void> deleteCategory(@PathVariable UUID id) {
        categoryService.softDeleteCategory(id);
        return ApiResponse.accepted("Category archived.");
    }

    @GetMapping("/brands")
    public ApiResponse<List<BrandEntity>> listBrands() {
        return ApiResponse.ok(categoryService.listBrands());
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER')")
    public ApiResponse<BrandEntity> createBrand(@Valid @RequestBody CreateBrandRequest request) {
        return ApiResponse.ok(categoryService.createBrand(request));
    }

    @GetMapping("/units")
    public ApiResponse<List<UnitEntity>> listUnits() {
        return ApiResponse.ok(categoryService.listUnits());
    }

    @PostMapping("/units")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN')")
    public ApiResponse<UnitEntity> createUnit(@Valid @RequestBody CreateUnitRequest request) {
        return ApiResponse.ok(categoryService.createUnit(request));
    }
}
