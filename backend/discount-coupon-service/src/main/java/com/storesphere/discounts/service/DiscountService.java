package com.storesphere.discounts.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.discounts.dto.DiscountDtos.*;
import com.storesphere.discounts.entity.CouponEntity;
import com.storesphere.discounts.entity.CouponRedemptionEntity;
import com.storesphere.discounts.entity.PromotionRuleEntity;
import com.storesphere.discounts.repository.CouponRedemptionRepository;
import com.storesphere.discounts.repository.CouponRepository;
import com.storesphere.discounts.repository.PromotionRuleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class DiscountService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "code", "discountValue", "expiresAt");

    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final PromotionRuleRepository promotionRepository;

    public DiscountService(
            CouponRepository couponRepository,
            CouponRedemptionRepository redemptionRepository,
            PromotionRuleRepository promotionRepository
    ) {
        this.couponRepository = couponRepository;
        this.redemptionRepository = redemptionRepository;
        this.promotionRepository = promotionRepository;
    }

    @Transactional(readOnly = true)
    public Page<CouponResponse> listCoupons(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return couponRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
    }

    @Transactional
    public CouponResponse createCoupon(CreateCouponRequest req) {
        String code = req.code().trim().toUpperCase();
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("COUPON_CODE_EXISTS", "Coupon code already exists: " + code);
        }
        CouponEntity c = new CouponEntity();
        c.setCode(code);
        c.setTitle(req.title().trim());
        c.setCouponType(req.couponType().trim().toUpperCase());
        c.setDiscountValue(req.discountValue());
        c.setMaxDiscountCap(req.maxDiscountCap());
        c.setScope(req.scope() != null ? req.scope().trim().toUpperCase() : "GLOBAL");
        c.setScopeTargetId(req.scopeTargetId());
        c.setMinOrderAmount(req.minOrderAmount() != null ? req.minOrderAmount() : BigDecimal.ZERO);
        c.setUsageLimit(req.usageLimit() != null ? req.usageLimit() : 1000);
        c.setPerCustomerLimit(req.perCustomerLimit() != null ? req.perCustomerLimit() : 5);
        c.setStartsAt(req.startsAt() != null ? req.startsAt() : Instant.now());
        c.setExpiresAt(req.expiresAt());
        c.setActive(true);
        return toResponse(couponRepository.save(c));
    }

    @Transactional
    public CouponResponse toggleCoupon(UUID id) {
        CouponEntity c = couponRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Coupon", id));
        c.setActive(!c.isActive());
        return toResponse(couponRepository.save(c));
    }

    @Transactional(readOnly = true)
    public List<PromotionResponse> listPromotions() {
        return promotionRepository.findAll().stream()
                .map(p -> new PromotionResponse(
                        p.getId(), p.getName(), p.getPromoType(), p.getDiscountValue(),
                        p.getMinOrderAmount(), p.getStoreId(), p.isActive(), p.getStartsAt(), p.getExpiresAt()
                ))
                .toList();
    }

    @Transactional
    public PromotionResponse createPromotion(CreatePromotionRequest req) {
        PromotionRuleEntity p = new PromotionRuleEntity();
        p.setName(req.name().trim());
        p.setPromoType(req.promoType().trim().toUpperCase());
        p.setDiscountValue(req.discountValue());
        p.setMinOrderAmount(req.minOrderAmount() != null ? req.minOrderAmount() : BigDecimal.ZERO);
        p.setStoreId(req.storeId());
        p.setStartsAt(req.startsAt() != null ? req.startsAt() : Instant.now());
        p.setExpiresAt(req.expiresAt());
        p.setActive(true);
        p = promotionRepository.save(p);
        return new PromotionResponse(
                p.getId(), p.getName(), p.getPromoType(), p.getDiscountValue(),
                p.getMinOrderAmount(), p.getStoreId(), p.isActive(), p.getStartsAt(), p.getExpiresAt()
        );
    }

    @Transactional(readOnly = true)
    public DiscountEvaluationResponse validateCoupon(ValidateCouponRequest req) {
        CouponEntity c = couponRepository.findByCodeIgnoreCase(req.couponCode().trim())
                .orElseThrow(() -> ResourceNotFoundException.of("Coupon", req.couponCode()));
        return evaluateCouponEligibility(c, req.storeId(), req.customerId(), req.orderAmount(), req.items());
    }

    @Transactional(readOnly = true)
    public DiscountEvaluationResponse evaluateBestOffer(EvaluateBestOfferRequest req) {
        BigDecimal bestDiscount = BigDecimal.ZERO;
        String bestCode = null;
        String bestType = "NONE";

        for (CouponEntity c : couponRepository.findAllByActiveTrue()) {
            DiscountEvaluationResponse eval = evaluateCouponEligibility(c, req.storeId(), req.customerId(), req.orderAmount(), req.items());
            if (eval.eligible() && eval.discountAmount().compareTo(bestDiscount) > 0) {
                bestDiscount = eval.discountAmount();
                bestCode = eval.appliedCode();
                bestType = eval.offerType();
            }
        }

        Instant now = Instant.now();
        for (PromotionRuleEntity promo : promotionRepository.findAllByActiveTrue()) {
            if (promo.getStartsAt().isAfter(now) || promo.getExpiresAt().isBefore(now)) continue;
            if (promo.getStoreId() != null && !promo.getStoreId().equals(req.storeId())) continue;
            if (req.orderAmount().compareTo(promo.getMinOrderAmount()) < 0) continue;

            BigDecimal d = computeDiscount(promo.getPromoType(), promo.getDiscountValue(), null, req.orderAmount(), req.items());
            if (d.compareTo(bestDiscount) > 0) {
                bestDiscount = d;
                bestCode = promo.getName();
                bestType = "PROMOTION:" + promo.getPromoType();
            }
        }

        return new DiscountEvaluationResponse(
                bestDiscount.compareTo(BigDecimal.ZERO) > 0,
                bestCode,
                bestType,
                bestDiscount,
                req.orderAmount().subtract(bestDiscount).max(BigDecimal.ZERO),
                bestCode != null ? "Best offer selected automatically" : "No eligible offer found"
        );
    }

    @Transactional
    public DiscountEvaluationResponse lockCouponForOrder(LockCouponRequest req) {
        CouponEntity coupon = couponRepository.findByCodeForUpdate(req.couponCode().trim())
                .orElseThrow(() -> ResourceNotFoundException.of("Coupon", req.couponCode()));

        var existingRedemption = redemptionRepository.findByCouponIdAndOrderId(coupon.getId(), req.orderId());
        if (existingRedemption.isPresent()) {
            BigDecimal d = existingRedemption.get().getDiscountAmount();
            return new DiscountEvaluationResponse(true, coupon.getCode(), coupon.getCouponType(),
                    d, req.orderAmount().subtract(d).max(BigDecimal.ZERO), "Already locked for order");
        }

        DiscountEvaluationResponse eval = evaluateCouponEligibility(
                coupon, req.storeId(), req.customerId(), req.orderAmount(), req.items());
        if (!eval.eligible()) {
            throw new BusinessRuleException("COUPON_INELIGIBLE", eval.reason());
        }

        coupon.setUsageCount(coupon.getUsageCount() + 1);
        couponRepository.save(coupon);

        CouponRedemptionEntity redemption = new CouponRedemptionEntity();
        redemption.setCouponId(coupon.getId());
        redemption.setOrderId(req.orderId());
        redemption.setCustomerId(req.customerId());
        redemption.setDiscountAmount(eval.discountAmount());
        redemption.setStatus("LOCKED");
        redemptionRepository.save(redemption);

        return eval;
    }

    @Transactional
    public void finalizeOrderRedemptions(UUID orderId) {
        for (CouponRedemptionEntity r : redemptionRepository.findAllByOrderIdAndStatus(orderId, "LOCKED")) {
            r.setStatus("REDEEMED");
            redemptionRepository.save(r);
        }
    }

    @Transactional
    public void releaseOrderRedemptions(UUID orderId) {
        for (CouponRedemptionEntity r : redemptionRepository.findAllByOrderIdAndStatus(orderId, "LOCKED")) {
            r.setStatus("RELEASED");
            redemptionRepository.save(r);
            couponRepository.findByIdForUpdate(r.getCouponId()).ifPresent(c -> {
                c.setUsageCount(Math.max(0, c.getUsageCount() - 1));
                couponRepository.save(c);
            });
        }
    }

    private DiscountEvaluationResponse evaluateCouponEligibility(
            CouponEntity c,
            UUID storeId,
            UUID customerId,
            BigDecimal orderAmount,
            List<CartLineEvaluation> items
    ) {
        Instant now = Instant.now();
        if (!c.isActive()) {
            return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Coupon is inactive.");
        }
        if (now.isBefore(c.getStartsAt()) || now.isAfter(c.getExpiresAt())) {
            return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Coupon is expired or not yet active.");
        }
        if (c.getUsageCount() >= c.getUsageLimit()) {
            return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Coupon usage limit reached.");
        }
        if (orderAmount.compareTo(c.getMinOrderAmount()) < 0) {
            return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Order amount below minimum " + c.getMinOrderAmount());
        }
        if ("STORE".equals(c.getScope()) && c.getScopeTargetId() != null && !c.getScopeTargetId().equals(storeId)) {
            return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Coupon is not valid for this store.");
        }
        if ("CATEGORY".equals(c.getScope()) && c.getScopeTargetId() != null) {
            boolean matchesCat = items != null && items.stream().anyMatch(i -> c.getScopeTargetId().equals(i.categoryId()));
            if (!matchesCat) {
                return ineligible(c.getCode(), c.getCouponType(), orderAmount, "No eligible category item in order.");
            }
        }
        if ("PRODUCT".equals(c.getScope()) && c.getScopeTargetId() != null) {
            boolean matchesProd = items != null && items.stream().anyMatch(i -> c.getScopeTargetId().equals(i.productId()));
            if (!matchesProd) {
                return ineligible(c.getCode(), c.getCouponType(), orderAmount, "No eligible product in order.");
            }
        }
        if (customerId != null) {
            long used = redemptionRepository.countByCouponIdAndCustomerIdAndStatusNot(c.getId(), customerId, "RELEASED");
            if (used >= c.getPerCustomerLimit()) {
                return ineligible(c.getCode(), c.getCouponType(), orderAmount, "Per-customer redemption limit reached.");
            }
        }

        BigDecimal discount = computeDiscount(c.getCouponType(), c.getDiscountValue(), c.getMaxDiscountCap(), orderAmount, items);
        return new DiscountEvaluationResponse(
                true,
                c.getCode(),
                c.getCouponType(),
                discount,
                orderAmount.subtract(discount).max(BigDecimal.ZERO),
                "Coupon applied"
        );
    }

    private BigDecimal computeDiscount(
            String type,
            BigDecimal value,
            BigDecimal maxCap,
            BigDecimal orderAmount,
            List<CartLineEvaluation> items
    ) {
        BigDecimal discount;
        if ("PERCENTAGE".equals(type)) {
            discount = orderAmount.multiply(value).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (maxCap != null && maxCap.compareTo(BigDecimal.ZERO) > 0) {
                discount = discount.min(maxCap);
            }
        } else if ("BOGO".equals(type)) {
            BigDecimal bogoDiscount = BigDecimal.ZERO;
            if (items != null) {
                for (CartLineEvaluation item : items) {
                    int pairs = item.quantity().intValue() / 2;
                    if (pairs > 0) {
                        bogoDiscount = bogoDiscount.add(item.unitPrice().multiply(BigDecimal.valueOf(pairs)));
                    }
                }
            }
            discount = bogoDiscount;
        } else {
            discount = value;
        }
        return discount.min(orderAmount).setScale(2, RoundingMode.HALF_UP);
    }

    private DiscountEvaluationResponse ineligible(String code, String type, BigDecimal orderAmount, String reason) {
        return new DiscountEvaluationResponse(false, code, type, BigDecimal.ZERO, orderAmount, reason);
    }

    private CouponResponse toResponse(CouponEntity c) {
        return new CouponResponse(
                c.getId(), c.getCode(), c.getTitle(), c.getCouponType(), c.getDiscountValue(),
                c.getMaxDiscountCap(), c.getScope(), c.getScopeTargetId(), c.getMinOrderAmount(),
                c.getUsageCount(), c.getUsageLimit(), c.getPerCustomerLimit(),
                c.getStartsAt(), c.getExpiresAt(), c.isActive()
        );
    }
}
