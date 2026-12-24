package com.storesphere.discounts.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.discounts.dto.DiscountDtos.*;
import com.storesphere.discounts.service.DiscountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class DiscountController {

    private final DiscountService discountService;

    public DiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }

    @GetMapping("/api/v1/discounts/coupons")
    public PagedResponse<CouponResponse> listCoupons(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(discountService.listCoupons(page, size, sort));
    }

    @PostMapping("/api/v1/discounts/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<CouponResponse> createCoupon(@Valid @RequestBody CreateCouponRequest request) {
        return ApiResponse.ok(discountService.createCoupon(request));
    }

    @PatchMapping("/api/v1/discounts/coupons/{id}/toggle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<CouponResponse> toggleCoupon(@PathVariable UUID id) {
        return ApiResponse.ok(discountService.toggleCoupon(id));
    }

    @GetMapping("/api/v1/discounts/promotions")
    public ApiResponse<List<PromotionResponse>> listPromotions() {
        return ApiResponse.ok(discountService.listPromotions());
    }

    @PostMapping("/api/v1/discounts/promotions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<PromotionResponse> createPromotion(@Valid @RequestBody CreatePromotionRequest request) {
        return ApiResponse.ok(discountService.createPromotion(request));
    }

    @PostMapping("/api/v1/discounts/validate")
    public ApiResponse<DiscountEvaluationResponse> validate(@Valid @RequestBody ValidateCouponRequest request) {
        return ApiResponse.ok(discountService.validateCoupon(request));
    }

    @PostMapping("/api/v1/discounts/evaluate-best")
    public ApiResponse<DiscountEvaluationResponse> evaluateBest(@Valid @RequestBody EvaluateBestOfferRequest request) {
        return ApiResponse.ok(discountService.evaluateBestOffer(request));
    }

    @PostMapping("/internal/v1/discounts/lock")
    public ApiResponse<DiscountEvaluationResponse> lockCoupon(@Valid @RequestBody LockCouponRequest request) {
        return ApiResponse.ok(discountService.lockCouponForOrder(request));
    }

    @PostMapping("/internal/v1/discounts/release/{orderId}")
    public ApiResponse<Void> release(@PathVariable UUID orderId) {
        discountService.releaseOrderRedemptions(orderId);
        return ApiResponse.accepted("Coupon locks released.");
    }
}
