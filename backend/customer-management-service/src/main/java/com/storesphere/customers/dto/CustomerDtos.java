package com.storesphere.customers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {}

    public record CreateCustomerRequest(
            UUID authUserId,
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String phone,
            String gstin,
            String stateCode,
            String segment
    ) {}

    public record UpdateCustomerRequest(
            String fullName,
            String phone,
            String gstin,
            String stateCode,
            String segment
    ) {}

    public record AddAddressRequest(
            @NotBlank String label,
            @NotBlank String line1,
            String line2,
            @NotBlank String city,
            @NotBlank String state,
            @NotBlank String stateCode,
            @NotBlank String postalCode,
            boolean defaultAddress
    ) {}

    public record StoreCreditRequest(
            @NotNull BigDecimal amountDelta,
            @NotBlank String reason,
            UUID referenceId
    ) {}

    public record LoyaltyPointsRequest(
            @Min(1) int points,
            @NotBlank String reason,
            UUID referenceId
    ) {}

    public record FeedbackRequest(
            UUID orderId,
            @Min(1) @Max(5) int rating,
            String comment
    ) {}

    public record AddressResponse(
            UUID id,
            String label,
            String line1,
            String line2,
            String city,
            String state,
            String stateCode,
            String postalCode,
            boolean defaultAddress
    ) {}

    public record LoyaltySummaryResponse(
            UUID customerId,
            int loyaltyPoints,
            String membershipTier,
            BigDecimal storeCredit,
            List<LoyaltyTransactionResponse> transactions
    ) {}

    public record LoyaltyTransactionResponse(
            UUID id,
            int pointsDelta,
            int balanceAfter,
            String reason,
            UUID referenceId,
            Instant createdAt
    ) {}

    public record CustomerOrderSummary(
            UUID orderId,
            String orderNumber,
            BigDecimal grandTotal,
            String status,
            Instant orderedAt
    ) {}

    public record SegmentSummary(
            String segment,
            long customerCount,
            BigDecimal totalSpent
    ) {}

    public record CustomerResponse(
            UUID id,
            UUID authUserId,
            String fullName,
            String email,
            String phone,
            String gstin,
            String stateCode,
            String segment,
            String membershipTier,
            int loyaltyPoints,
            BigDecimal storeCredit,
            BigDecimal totalSpent,
            int ordersCount,
            List<AddressResponse> addresses
    ) {}
}
