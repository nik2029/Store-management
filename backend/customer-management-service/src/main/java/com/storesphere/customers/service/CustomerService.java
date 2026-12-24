package com.storesphere.customers.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.customers.dto.CustomerDtos.*;
import com.storesphere.customers.entity.CustomerAddressEntity;
import com.storesphere.customers.entity.CustomerEntity;
import com.storesphere.customers.entity.CustomerFeedbackEntity;
import com.storesphere.customers.entity.CustomerOrderHistoryEntity;
import com.storesphere.customers.entity.LoyaltyTransactionEntity;
import com.storesphere.customers.entity.StoreCreditTransactionEntity;
import com.storesphere.customers.repository.CustomerAddressRepository;
import com.storesphere.customers.repository.CustomerFeedbackRepository;
import com.storesphere.customers.repository.CustomerOrderHistoryRepository;
import com.storesphere.customers.repository.CustomerRepository;
import com.storesphere.customers.repository.LoyaltyTransactionRepository;
import com.storesphere.customers.repository.StoreCreditTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "fullName", "totalSpent", "loyaltyPoints");

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final LoyaltyTransactionRepository loyaltyRepository;
    private final StoreCreditTransactionRepository creditRepository;
    private final CustomerFeedbackRepository feedbackRepository;
    private final CustomerOrderHistoryRepository orderHistoryRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            LoyaltyTransactionRepository loyaltyRepository,
            StoreCreditTransactionRepository creditRepository,
            CustomerFeedbackRepository feedbackRepository,
            CustomerOrderHistoryRepository orderHistoryRepository
    ) {
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.loyaltyRepository = loyaltyRepository;
        this.creditRepository = creditRepository;
        this.feedbackRepository = feedbackRepository;
        this.orderHistoryRepository = orderHistoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> listCustomers(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return customerRepository.findAllByDeletedAtIsNull(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(UUID id) {
        return toResponse(findActive(id));
    }

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest req) {
        if (customerRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(req.email().trim())) {
            throw new ConflictException("CUSTOMER_EMAIL_EXISTS", "Customer email already exists.");
        }
        CustomerEntity c = new CustomerEntity();
        c.setAuthUserId(req.authUserId());
        c.setFullName(req.fullName().trim());
        c.setEmail(req.email().trim().toLowerCase());
        c.setPhone(req.phone().trim());
        c.setGstin(req.gstin());
        c.setStateCode(req.stateCode() != null ? req.stateCode().trim().toUpperCase() : "27");
        c.setSegment(req.segment() != null ? req.segment().trim().toUpperCase() : "NEW");
        return toResponse(customerRepository.save(c));
    }

    @Transactional
    public CustomerResponse updateCustomer(UUID id, UpdateCustomerRequest req) {
        CustomerEntity c = findActive(id);
        if (req.fullName() != null && !req.fullName().isBlank()) c.setFullName(req.fullName().trim());
        if (req.phone() != null && !req.phone().isBlank()) c.setPhone(req.phone().trim());
        if (req.gstin() != null) c.setGstin(req.gstin());
        if (req.stateCode() != null && !req.stateCode().isBlank()) c.setStateCode(req.stateCode().trim().toUpperCase());
        if (req.segment() != null && !req.segment().isBlank()) c.setSegment(req.segment().trim().toUpperCase());
        return toResponse(customerRepository.save(c));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(UUID customerId) {
        findActive(customerId);
        return addressRepository.findAllByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(customerId)
                .stream().map(this::toAddressResponse).toList();
    }

    @Transactional
    public AddressResponse addAddress(UUID customerId, AddAddressRequest req) {
        findActive(customerId);
        if (req.defaultAddress()) {
            for (CustomerAddressEntity a : addressRepository.findAllByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(customerId)) {
                a.setDefaultAddress(false);
                addressRepository.save(a);
            }
        }
        CustomerAddressEntity addr = new CustomerAddressEntity();
        addr.setCustomerId(customerId);
        addr.setLabel(req.label().trim());
        addr.setLine1(req.line1().trim());
        addr.setLine2(req.line2());
        addr.setCity(req.city().trim());
        addr.setState(req.state().trim());
        addr.setStateCode(req.stateCode().trim().toUpperCase());
        addr.setPostalCode(req.postalCode().trim());
        addr.setDefaultAddress(req.defaultAddress());
        return toAddressResponse(addressRepository.save(addr));
    }

    @Transactional
    public void deleteAddress(UUID customerId, UUID addressId) {
        findActive(customerId);
        CustomerAddressEntity addr = addressRepository.findById(addressId)
                .filter(a -> a.getCustomerId().equals(customerId))
                .orElseThrow(() -> ResourceNotFoundException.of("CustomerAddress", addressId));
        addressRepository.delete(addr);
    }

    @Transactional(readOnly = true)
    public LoyaltySummaryResponse getLoyalty(UUID customerId) {
        CustomerEntity c = findActive(customerId);
        List<LoyaltyTransactionResponse> tx = loyaltyRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(t -> new LoyaltyTransactionResponse(t.getId(), t.getPointsDelta(), t.getBalanceAfter(), t.getReason(), t.getReferenceId(), t.getCreatedAt()))
                .toList();
        return new LoyaltySummaryResponse(c.getId(), c.getLoyaltyPoints(), c.getMembershipTier(), c.getStoreCredit(), tx);
    }

    @Transactional
    public LoyaltySummaryResponse earnPoints(UUID customerId, LoyaltyPointsRequest req) {
        CustomerEntity c = findActive(customerId);
        int next = c.getLoyaltyPoints() + req.points();
        c.setLoyaltyPoints(next);
        customerRepository.save(c);
        recordLoyalty(customerId, req.points(), next, req.reason(), req.referenceId());
        return getLoyalty(customerId);
    }

    @Transactional
    public LoyaltySummaryResponse redeemPoints(UUID customerId, LoyaltyPointsRequest req) {
        CustomerEntity c = findActive(customerId);
        if (c.getLoyaltyPoints() < req.points()) {
            throw new BusinessRuleException("INSUFFICIENT_LOYALTY_POINTS",
                    "Available points " + c.getLoyaltyPoints() + " is less than requested " + req.points());
        }
        int next = c.getLoyaltyPoints() - req.points();
        c.setLoyaltyPoints(next);
        customerRepository.save(c);
        recordLoyalty(customerId, -req.points(), next, req.reason(), req.referenceId());
        return getLoyalty(customerId);
    }

    @Transactional
    public CustomerResponse adjustStoreCredit(UUID customerId, StoreCreditRequest req) {
        CustomerEntity c = findActive(customerId);
        BigDecimal next = c.getStoreCredit().add(req.amountDelta());
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("INSUFFICIENT_STORE_CREDIT", "Store credit cannot become negative.");
        }
        c.setStoreCredit(next);
        c = customerRepository.save(c);

        StoreCreditTransactionEntity tx = new StoreCreditTransactionEntity();
        tx.setCustomerId(customerId);
        tx.setAmountDelta(req.amountDelta());
        tx.setBalanceAfter(next);
        tx.setReason(req.reason().trim());
        tx.setReferenceId(req.referenceId());
        creditRepository.save(tx);
        return toResponse(c);
    }

    @Transactional
    public void recordConfirmedOrder(UUID customerId, UUID orderId, String orderNumber, BigDecimal grandTotal) {
        customerRepository.findByIdAndDeletedAtIsNull(customerId).ifPresent(c -> {
            if (orderHistoryRepository.findByOrderId(orderId).isEmpty()) {
                CustomerOrderHistoryEntity hist = new CustomerOrderHistoryEntity();
                hist.setCustomerId(customerId);
                hist.setOrderId(orderId);
                hist.setOrderNumber(orderNumber);
                hist.setGrandTotal(grandTotal);
                hist.setStatus("CONFIRMED");
                hist.setOrderedAt(Instant.now());
                orderHistoryRepository.save(hist);

                c.setOrdersCount(c.getOrdersCount() + 1);
                c.setTotalSpent(c.getTotalSpent().add(grandTotal));
                int earned = grandTotal.intValue() / 100;
                if (earned > 0) {
                    c.setLoyaltyPoints(c.getLoyaltyPoints() + earned);
                    recordLoyalty(customerId, earned, c.getLoyaltyPoints(), "Order " + orderNumber, orderId);
                }
                if (c.getTotalSpent().compareTo(new BigDecimal("50000")) >= 0) {
                    c.setMembershipTier("PLATINUM");
                    c.setSegment("VIP");
                } else if (c.getTotalSpent().compareTo(new BigDecimal("15000")) >= 0) {
                    c.setMembershipTier("GOLD");
                    if ("NEW".equals(c.getSegment())) c.setSegment("LOYAL");
                }
                customerRepository.save(c);
            }
        });
    }

    @Transactional(readOnly = true)
    public List<CustomerOrderSummary> getCustomerOrders(UUID customerId) {
        findActive(customerId);
        return orderHistoryRepository.findAllByCustomerIdOrderByOrderedAtDesc(customerId).stream()
                .map(o -> new CustomerOrderSummary(o.getOrderId(), o.getOrderNumber(), o.getGrandTotal(), o.getStatus(), o.getOrderedAt()))
                .toList();
    }

    @Transactional
    public CustomerFeedbackEntity submitFeedback(UUID customerId, FeedbackRequest req) {
        findActive(customerId);
        CustomerFeedbackEntity fb = new CustomerFeedbackEntity();
        fb.setCustomerId(customerId);
        fb.setOrderId(req.orderId());
        fb.setRating(req.rating());
        fb.setComment(req.comment());
        return feedbackRepository.save(fb);
    }

    @Transactional(readOnly = true)
    public List<SegmentSummary> getSegments() {
        Map<String, List<CustomerEntity>> grouped = customerRepository.findAll().stream()
                .filter(c -> !c.isDeleted())
                .collect(Collectors.groupingBy(CustomerEntity::getSegment));

        return grouped.entrySet().stream()
                .map(e -> new SegmentSummary(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().map(CustomerEntity::getTotalSpent).reduce(BigDecimal.ZERO, BigDecimal::add)
                ))
                .toList();
    }

    private void recordLoyalty(UUID customerId, int delta, int balanceAfter, String reason, UUID refId) {
        LoyaltyTransactionEntity tx = new LoyaltyTransactionEntity();
        tx.setCustomerId(customerId);
        tx.setPointsDelta(delta);
        tx.setBalanceAfter(balanceAfter);
        tx.setReason(reason);
        tx.setReferenceId(refId);
        loyaltyRepository.save(tx);
    }

    private CustomerEntity findActive(UUID id) {
        return customerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Customer", id));
    }

    private CustomerResponse toResponse(CustomerEntity c) {
        List<AddressResponse> addresses = addressRepository.findAllByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(c.getId())
                .stream().map(this::toAddressResponse).toList();
        return new CustomerResponse(
                c.getId(), c.getAuthUserId(), c.getFullName(), c.getEmail(), c.getPhone(),
                c.getGstin(), c.getStateCode(), c.getSegment(), c.getMembershipTier(),
                c.getLoyaltyPoints(), c.getStoreCredit(), c.getTotalSpent(), c.getOrdersCount(), addresses
        );
    }

    private AddressResponse toAddressResponse(CustomerAddressEntity a) {
        return new AddressResponse(
                a.getId(), a.getLabel(), a.getLine1(), a.getLine2(),
                a.getCity(), a.getState(), a.getStateCode(), a.getPostalCode(), a.isDefaultAddress()
        );
    }
}
