package com.storesphere.orders.entity;

import com.storesphere.common.exception.ConflictException;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Strict 11-state Order Finite State Machine.
 */
public enum OrderStatus {
    CREATED,
    PENDING_PAYMENT,
    PAYMENT_CONFIRMED,
    PROCESSING,
    READY_FOR_PICKUP,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    RETURN_REQUESTED,
    RETURNED,
    REFUNDED;

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(CREATED, EnumSet.of(PENDING_PAYMENT, PAYMENT_CONFIRMED, CANCELLED));
        ALLOWED_TRANSITIONS.put(PENDING_PAYMENT, EnumSet.of(PAYMENT_CONFIRMED, CANCELLED));
        ALLOWED_TRANSITIONS.put(PAYMENT_CONFIRMED, EnumSet.of(PROCESSING, CANCELLED, REFUNDED));
        ALLOWED_TRANSITIONS.put(PROCESSING, EnumSet.of(READY_FOR_PICKUP, SHIPPED, CANCELLED));
        ALLOWED_TRANSITIONS.put(READY_FOR_PICKUP, EnumSet.of(DELIVERED, CANCELLED));
        ALLOWED_TRANSITIONS.put(SHIPPED, EnumSet.of(DELIVERED));
        ALLOWED_TRANSITIONS.put(DELIVERED, EnumSet.of(RETURN_REQUESTED));
        ALLOWED_TRANSITIONS.put(CANCELLED, EnumSet.of(REFUNDED));
        ALLOWED_TRANSITIONS.put(RETURN_REQUESTED, EnumSet.of(RETURNED));
        ALLOWED_TRANSITIONS.put(RETURNED, EnumSet.of(REFUNDED));
        ALLOWED_TRANSITIONS.put(REFUNDED, EnumSet.noneOf(OrderStatus.class));
    }

    public void validateTransition(OrderStatus next) {
        if (!ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(next)) {
            throw new ConflictException(
                    "INVALID_ORDER_STATE_TRANSITION",
                    "Transition from " + this.name() + " to " + next.name() + " is not permitted."
            );
        }
    }
}
