package com.storesphere.catalog.controller;

import com.storesphere.catalog.dto.ProductDtos.*;
import com.storesphere.catalog.entity.StoreProductPriceEntity;
import com.storesphere.catalog.service.ProductCatalogService;
import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
public class ProductController {

    private final ProductCatalogService catalogService;

    public ProductController(ProductCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/v1/products")
    public PagedResponse<ProductResponse> searchProducts(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(catalogService.searchProducts(categoryId, status, q, page, size, sort));
    }

    @GetMapping("/api/v1/products/{id}")
    public ApiResponse<ProductResponse> getProduct(@PathVariable UUID id) {
        return ApiResponse.ok(catalogService.getProduct(id));
    }

    @GetMapping("/api/v1/products/barcode/{code}")
    public ApiResponse<VariantResponse> findByBarcode(@PathVariable String code) {
        return ApiResponse.ok(catalogService.findByBarcode(code));
    }

    @PostMapping("/api/v1/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        return ApiResponse.ok(catalogService.createProduct(request));
    }

    @PutMapping("/api/v1/products/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<ProductResponse> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return ApiResponse.ok(catalogService.updateProduct(id, request));
    }

    @DeleteMapping("/api/v1/products/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN')")
    public ApiResponse<Void> deleteProduct(@PathVariable UUID id) {
        catalogService.softDeleteProduct(id);
        return ApiResponse.accepted("Product soft-deleted.");
    }

    @PostMapping("/api/v1/products/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER')")
    public ApiResponse<ProductResponse> archiveProduct(@PathVariable UUID id) {
        return ApiResponse.ok(catalogService.archiveProduct(id));
    }

    @PostMapping(value = "/api/v1/products/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER')")
    public ApiResponse<ProductImageResponse> uploadImage(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID variantId,
            @RequestParam(defaultValue = "false") boolean primary,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(catalogService.uploadImage(id, variantId, primary, file));
    }

    @GetMapping("/api/v1/products/{id}/images")
    public ApiResponse<List<ProductImageResponse>> listImages(@PathVariable UUID id) {
        return ApiResponse.ok(catalogService.listImages(id));
    }

    @PutMapping("/api/v1/products/{id}/store-pricing")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<StoreProductPriceEntity> setStorePrice(
            @PathVariable UUID id,
            @Valid @RequestBody StorePriceOverrideRequest request
    ) {
        return ApiResponse.ok(catalogService.setStorePrice(id, request));
    }

    @GetMapping(value = "/api/v1/products/variants/{variantId}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> variantQr(@PathVariable UUID variantId) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(catalogService.generateQrCodePng(variantId));
    }

    @PostMapping(value = "/api/v1/products/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<BulkImportSummary> importCsv(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(catalogService.importCsv(file));
    }

    @GetMapping("/api/v1/products/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','ACCOUNTANT')")
    public ResponseEntity<byte[]> exportXlsx() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=storesphere-products.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(catalogService.exportXlsx());
    }

    @GetMapping("/internal/v1/products/variants/{variantId}")
    public ApiResponse<VariantResponse> internalVariant(@PathVariable UUID variantId) {
        return ApiResponse.ok(catalogService.findByVariantId(variantId));
    }

    @GetMapping("/internal/v1/products/skus/{sku}")
    public ApiResponse<VariantResponse> internalBySku(@PathVariable String sku) {
        return ApiResponse.ok(catalogService.findBySku(sku));
    }
}
