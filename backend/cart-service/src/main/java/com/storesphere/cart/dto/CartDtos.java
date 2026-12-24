package com.storesphere.cart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CartDtos {

    private CartDtos() {}

    public record AddCartItemRequest(
            UUID storeId,
            UUID variantId,
            @NotBlank String sku,
            @NotBlank String productName,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            BigDecimal gstRate
    ) {}

    public record UpdateCartItemRequest(
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record MergeCartRequest(
            @NotBlank String guestId
    ) {}

    public record ApplyCouponRequest(
            @NotBlank String couponCode,
            BigDecimal discountAmount
    ) {}

    public record CartItemResponse(
            UUID id,
            UUID variantId,
            String sku,
            String productName,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            BigDecimal lineTotal
    ) {}

    public record CartResponse(
            UUID id,
            String ownerKey,
            UUID storeId,
            String couponCode,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal grandTotal,
            String currency,
            List<CartItemResponse> items
    ) {}
}
