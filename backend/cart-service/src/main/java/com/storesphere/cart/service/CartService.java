package com.storesphere.cart.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.cart.dto.CartDtos.*;
import com.storesphere.cart.entity.CartEntity;
import com.storesphere.cart.entity.CartItemEntity;
import com.storesphere.cart.repository.CartItemRepository;
import com.storesphere.cart.repository.CartRepository;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class CartService {

    private static final Duration CART_TTL = Duration.ofDays(7);

    private final CartRepository cartRepository;
    private final CartItemRepository itemRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository itemRepository,
            ObjectProvider<StringRedisTemplate> redisProvider,
            ObjectMapper objectMapper
    ) {
        this.cartRepository = cartRepository;
        this.itemRepository = itemRepository;
        this.redisTemplate = redisProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CartResponse getCart(String guestId) {
        CartEntity cart = getOrCreateCart(resolveOwnerKey(guestId));
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(String guestId, AddCartItemRequest req) {
        CartEntity cart = getOrCreateCart(resolveOwnerKey(guestId));
        if (req.storeId() != null) {
            cart.setStoreId(req.storeId());
            cart = cartRepository.save(cart);
        }
        String sku = req.sku().trim().toUpperCase();
        CartItemEntity item = itemRepository.findByCartIdAndSkuIgnoreCase(cart.getId(), sku)
                .orElseGet(CartItemEntity::new);
        item.setCartId(cart.getId());
        item.setVariantId(req.variantId());
        item.setSku(sku);
        item.setProductName(req.productName().trim());
        item.setQuantity(item.getId() != null ? item.getQuantity().add(req.quantity()) : req.quantity());
        item.setUnitPrice(req.unitPrice());
        item.setGstRate(req.gstRate() != null ? req.gstRate() : new BigDecimal("18.00"));
        itemRepository.save(item);

        CartResponse response = toResponse(cart);
        syncRedis(response);
        return response;
    }

    @Transactional
    public CartResponse updateItem(String guestId, UUID itemId, UpdateCartItemRequest req) {
        CartEntity cart = getOrCreateCart(resolveOwnerKey(guestId));
        CartItemEntity item = itemRepository.findById(itemId)
                .filter(i -> i.getCartId().equals(cart.getId()))
                .orElseThrow(() -> ResourceNotFoundException.of("CartItem", itemId));
        item.setQuantity(req.quantity());
        itemRepository.save(item);

        CartResponse response = toResponse(cart);
        syncRedis(response);
        return response;
    }

    @Transactional
    public CartResponse removeItem(String guestId, UUID itemId) {
        CartEntity cart = getOrCreateCart(resolveOwnerKey(guestId));
        CartItemEntity item = itemRepository.findById(itemId)
                .filter(i -> i.getCartId().equals(cart.getId()))
                .orElseThrow(() -> ResourceNotFoundException.of("CartItem", itemId));
        itemRepository.delete(item);

        CartResponse response = toResponse(cart);
        syncRedis(response);
        return response;
    }

    @Transactional
    public CartResponse mergeGuestCart(MergeCartRequest req) {
        UUID userId = UserContextHolder.requireCurrent().userId();
        String userKey = "user:" + userId;
        String guestKey = "guest:" + req.guestId().trim();

        CartEntity userCart = getOrCreateCart(userKey);
        cartRepository.findByOwnerKey(guestKey).ifPresent(guestCart -> {
            List<CartItemEntity> guestItems = itemRepository.findAllByCartIdOrderByCreatedAtAsc(guestCart.getId());
            for (CartItemEntity gi : guestItems) {
                CartItemEntity target = itemRepository.findByCartIdAndSkuIgnoreCase(userCart.getId(), gi.getSku())
                        .orElseGet(CartItemEntity::new);
                target.setCartId(userCart.getId());
                target.setVariantId(gi.getVariantId());
                target.setSku(gi.getSku());
                target.setProductName(gi.getProductName());
                target.setQuantity(target.getId() != null ? target.getQuantity().add(gi.getQuantity()) : gi.getQuantity());
                target.setUnitPrice(gi.getUnitPrice());
                target.setGstRate(gi.getGstRate());
                itemRepository.save(target);
            }
            if (userCart.getStoreId() == null && guestCart.getStoreId() != null) {
                userCart.setStoreId(guestCart.getStoreId());
                cartRepository.save(userCart);
            }
            itemRepository.deleteAllByCartId(guestCart.getId());
            cartRepository.delete(guestCart);
            evictRedis(guestKey);
        });

        CartResponse response = toResponse(userCart);
        syncRedis(response);
        return response;
    }

    @Transactional
    public CartResponse applyCoupon(String guestId, ApplyCouponRequest req) {
        CartEntity cart = getOrCreateCart(resolveOwnerKey(guestId));
        cart.setCouponCode(req.couponCode().trim().toUpperCase());
        cart.setDiscountAmount(req.discountAmount() != null ? req.discountAmount() : BigDecimal.ZERO);
        cart = cartRepository.save(cart);

        CartResponse response = toResponse(cart);
        syncRedis(response);
        return response;
    }

    @Transactional
    public void clearCart(String guestId) {
        String ownerKey = resolveOwnerKey(guestId);
        cartRepository.findByOwnerKey(ownerKey).ifPresent(cart -> {
            itemRepository.deleteAllByCartId(cart.getId());
            cart.setCouponCode(null);
            cart.setDiscountAmount(BigDecimal.ZERO);
            cartRepository.save(cart);
        });
        evictRedis(ownerKey);
    }

    private String resolveOwnerKey(String guestId) {
        return UserContextHolder.get()
                .map(UserContext::userId)
                .map(id -> "user:" + id)
                .orElseGet(() -> {
                    if (guestId != null && !guestId.isBlank()) {
                        return "guest:" + guestId.trim();
                    }
                    throw new BadRequestException("CART_OWNER_REQUIRED", "Authenticated user or X-Guest-Id is required.");
                });
    }

    private CartEntity getOrCreateCart(String ownerKey) {
        return cartRepository.findByOwnerKey(ownerKey).orElseGet(() -> {
            CartEntity cart = new CartEntity();
            cart.setOwnerKey(ownerKey);
            return cartRepository.save(cart);
        });
    }

    private CartResponse toResponse(CartEntity cart) {
        List<CartItemResponse> items = itemRepository.findAllByCartIdOrderByCreatedAtAsc(cart.getId()).stream()
                .map(i -> new CartItemResponse(
                        i.getId(), i.getVariantId(), i.getSku(), i.getProductName(),
                        i.getQuantity(), i.getUnitPrice(), i.getGstRate(),
                        i.getQuantity().multiply(i.getUnitPrice()).setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();
        BigDecimal subtotal = items.stream().map(CartItemResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = cart.getDiscountAmount().min(subtotal);
        BigDecimal grandTotal = subtotal.subtract(discount).max(BigDecimal.ZERO);
        return new CartResponse(
                cart.getId(), cart.getOwnerKey(), cart.getStoreId(), cart.getCouponCode(),
                subtotal, discount, grandTotal, cart.getCurrency(), items
        );
    }

    private void syncRedis(CartResponse response) {
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(
                        "cart:" + response.ownerKey(),
                        objectMapper.writeValueAsString(response),
                        CART_TTL
                );
            } catch (Exception ignored) {
            }
        }
    }

    private void evictRedis(String ownerKey) {
        if (redisTemplate != null) {
            try {
                redisTemplate.delete("cart:" + ownerKey);
            } catch (Exception ignored) {
            }
        }
    }
}
