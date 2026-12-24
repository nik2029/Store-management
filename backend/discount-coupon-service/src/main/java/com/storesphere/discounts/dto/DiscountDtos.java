package com.storesphere.discounts.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DiscountDtos {

    private DiscountDtos() {}

    public record CreateCouponRequest(
            @NotBlank String code,
            @NotBlank String title,
            @NotBlank String couponType,
            @NotNull @DecimalMin("0.01") BigDecimal discountValue,
            BigDecimal maxDiscountCap,
            String scope,
            UUID scopeTargetId,
            BigDecimal minOrderAmount,
            @Min(1) Integer usageLimit,
            @Min(1) Integer perCustomerLimit,
            Instant startsAt,
            @NotNull Instant expiresAt
    ) {}

    public record CreatePromotionRequest(
            @NotBlank String name,
            @NotBlank String promoType,
            @NotNull @DecimalMin("0.01") BigDecimal discountValue,
            BigDecimal minOrderAmount,
            UUID storeId,
            Instant startsAt,
            @NotNull Instant expiresAt
    ) {}

    public record CartLineEvaluation(
            UUID productId,
            UUID categoryId,
            BigDecimal quantity,
            BigDecimal unitPrice
    ) {}

    public record ValidateCouponRequest(
            @NotBlank String couponCode,
            UUID storeId,
            UUID customerId,
            @NotNull @DecimalMin("0.00") BigDecimal orderAmount,
            List<CartLineEvaluation> items
    ) {}

    public record EvaluateBestOfferRequest(
            UUID storeId,
            UUID customerId,
            @NotNull @DecimalMin("0.00") BigDecimal orderAmount,
            List<CartLineEvaluation> items
    ) {}

    public record LockCouponRequest(
            @NotBlank String couponCode,
            @NotNull UUID orderId,
            UUID storeId,
            UUID customerId,
            @NotNull @DecimalMin("0.00") BigDecimal orderAmount,
            List<CartLineEvaluation> items
    ) {}

    public record DiscountEvaluationResponse(
            boolean eligible,
            String appliedCode,
            String offerType,
            BigDecimal discountAmount,
            BigDecimal finalPayableAmount,
            String reason
    ) {}

    public record CouponResponse(
            UUID id,
            String code,
            String title,
            String couponType,
            BigDecimal discountValue,
            BigDecimal maxDiscountCap,
            String scope,
            UUID scopeTargetId,
            BigDecimal minOrderAmount,
            int usageCount,
            int usageLimit,
            int perCustomerLimit,
            Instant startsAt,
            Instant expiresAt,
            boolean active
    ) {}

    public record PromotionResponse(
            UUID id,
            String name,
            String promoType,
            BigDecimal discountValue,
            BigDecimal minOrderAmount,
            UUID storeId,
            boolean active,
            Instant startsAt,
            Instant expiresAt
    ) {}
}
