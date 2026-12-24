package com.storesphere.payments.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.common.web.StoreSphereHeaders;
import com.storesphere.payments.dto.PaymentDtos.*;
import com.storesphere.payments.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/api/v1/payments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT','CASHIER')")
    public PagedResponse<PaymentResponse> listPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(paymentService.listPayments(page, size, sort));
    }

    @GetMapping("/api/v1/payments/{id}")
    public ApiResponse<PaymentResponse> getPayment(@PathVariable UUID id) {
        return ApiResponse.ok(paymentService.getPayment(id));
    }

    @PostMapping({"/api/v1/payments/intents", "/internal/v1/payments/intents"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> createIntent(
            @Valid @RequestBody CreatePaymentIntentRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(paymentService.createIntent(request, idempotencyKey));
    }

    @PostMapping("/api/v1/payments/verify")
    public ApiResponse<PaymentResponse> verify(@Valid @RequestBody VerifyPaymentRequest request) {
        return ApiResponse.ok(paymentService.verifyRazorpayPayment(request));
    }

    @PostMapping({"/api/v1/payments/cash", "/internal/v1/payments/cash"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> settleCash(
            @Valid @RequestBody CashPaymentRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(paymentService.settleCash(request, idempotencyKey));
    }

    @PostMapping("/api/v1/payments/{id}/refund")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ApiResponse<RefundResponse> refund(
            @PathVariable UUID id,
            @Valid @RequestBody RefundPaymentRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(paymentService.refundPayment(id, request, idempotencyKey));
    }

    @PostMapping("/api/v1/payments/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<ReconciliationSummaryResponse> reconcile() {
        return ApiResponse.ok(paymentService.reconcile());
    }

    @PostMapping("/api/v1/payments/webhooks/razorpay")
    public ApiResponse<WebhookAckResponse> razorpayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId
    ) {
        return ApiResponse.ok(paymentService.handleRazorpayWebhook(rawPayload, signature, eventId));
    }

    @PostMapping("/api/v1/payments/webhooks/stripe")
    public ApiResponse<WebhookAckResponse> stripeWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature
    ) {
        return ApiResponse.ok(paymentService.handleStripeWebhook(rawPayload, signature));
    }
}
