package com.storesphere.cart.controller;

import com.storesphere.cart.dto.CartDtos.*;
import com.storesphere.cart.service.CartService;
import com.storesphere.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<CartResponse> getCart(@RequestHeader(value = "X-Guest-Id", required = false) String guestId) {
        return ApiResponse.ok(cartService.getCart(guestId));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        return ApiResponse.ok(cartService.addItem(guestId, request));
    }

    @PatchMapping("/items/{itemId}")
    public ApiResponse<CartResponse> updateItem(
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return ApiResponse.ok(cartService.updateItem(guestId, itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @PathVariable UUID itemId
    ) {
        return ApiResponse.ok(cartService.removeItem(guestId, itemId));
    }

    @PostMapping("/merge")
    public ApiResponse<CartResponse> merge(@Valid @RequestBody MergeCartRequest request) {
        return ApiResponse.ok(cartService.mergeGuestCart(request));
    }

    @PostMapping("/apply-coupon")
    public ApiResponse<CartResponse> applyCoupon(
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @Valid @RequestBody ApplyCouponRequest request
    ) {
        return ApiResponse.ok(cartService.applyCoupon(guestId, request));
    }

    @DeleteMapping
    public ApiResponse<Void> clear(@RequestHeader(value = "X-Guest-Id", required = false) String guestId) {
        cartService.clearCart(guestId);
        return ApiResponse.accepted("Cart cleared.");
    }
}
