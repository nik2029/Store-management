# StoreSphere — System Architecture & Requirements Analysis

## 1. Executive Summary

**StoreSphere** is an enterprise-grade, multi-tenant, multi-store **Store Management, Point-of-Sale (POS), Supply Chain, and E-Commerce Platform** engineered on **Java 21**, **Spring Boot 3.5.x**, **Spring Cloud 2025**, **PostgreSQL (Primary + Read Replicas)**, **Redis**, **Apache Kafka**, **S3-compatible Object Storage (MinIO/AWS S3)**, and a **React 19 + TypeScript + Vite + Tailwind CSS** operational dashboard & storefront.

The architecture strictly balances **domain isolation** and **operational pragmatism**:
- **Clear Bounded Contexts**: 19 domain & edge microservices, each owning its data schema and business invariants.
- **Zero Distributed 2PC**: Cross-service workflows use **Saga Orchestration/Choreography** backed by the **Transactional Outbox Pattern** and idempotent consumers.
- **Concurrency-Safe Inventory & Payments**: Atomic database row/optimistic locking (`SELECT ... FOR UPDATE` + `@Version`) for stock reservations and idempotency keys + server-side HMAC signature verification for payments.
- **Production Operations First**: Externalized configuration, graceful shutdown, health probes, primary/read-replica SQL routing, distributed Redis rate limiting, OpenTelemetry tracing, Prometheus/Grafana metrics, and structured JSON logging for OpenSearch.

---

## 2. Requirements Analysis Matrix

### 2.1 Core Business Capabilities & Service Mapping

| Domain Area | Key Business Capabilities | Owning Service(s) |
|---|---|---|
| **Edge & Config** | TLS termination, LB, IP/user rate limiting, JWT pre-validation, routing, centralized YAML config | Nginx LB, `api-gateway`, `config-server` |
| **Identity & Access** | Registration, Login, JWT access + rotating refresh tokens, logout revocation, OTP/email verification, password reset, brute-force lockout, 11 RBAC roles, store-scoped permissions | `auth-service`, `user-management-service` |
| **Multi-Store & Warehouse** | Store lifecycle (open/close/hours), store-specific pricing/tax/inventory, staff assignment, warehouses/bins/racks, stock transfers & allocations | `store-management-service`, `warehouse-management-service` |
| **Catalog & Taxonomy** | Products, SKU/Barcode/QR generation, variants (size/color/unit), galleries, wholesale/retail pricing, HSN/GST tax config, expiry/batch flags, bulk CSV/Excel import/export | `product-catalog-service`, `category-management-service` |
| **Inventory Engine** | Real-time stock ledger, stock-in/out/adjustments, atomic reservation & release, low/out-of-stock alerts, batch/serial/expiry tracking, valuation (FIFO/WAC), forecasting, negative-stock guard | `inventory-management-service` |
| **Procurement & Suppliers** | Supplier KYC/GSTIN, supplier catalogs, Purchase Orders & multi-level approvals, Goods Received Notes (GRN), partial deliveries, purchase returns, payable balances & payments | `supplier-management-service`, `purchase-management-service` |
| **Sales, Cart, POS & Orders** | Cart (Redis + DB merge), 11-state Order FSM, POS cash register & shift reconciliation, partial cancellations, returns/refunds, shipping tracking | `cart-service`, `order-management-service` |
| **Promotions & Payments** | Coupons, %/fixed/BOGO/store/category rules, auto-best-offer, Razorpay (India/UPI/Card) & Stripe gateways, Cash POS, webhooks, server-side signature check, idempotency | `discount-coupon-service`, `payment-service` |
| **Customers & Billing** | Customer profiles, multi-address book, loyalty points, membership tiers, store credit, segmentation, Indian GST (CGST/SGST/IGST) engine, PDF invoices, credit/debit notes | `customer-management-service`, `invoice-billing-service` |
| **Real-Time, BI & Compliance** | WebSocket STOMP live dashboard updates, email/SMS alerts, CQRS read-replica reports (PDF/Excel), immutable masked audit trail | `notification-service`, `reporting-analytics-service`, `audit-log-service` |

### 2.2 Non-Functional Requirements (NFRs)

- **Availability**: 99.9% target SLA via stateless horizontal replicas, Nginx/K8s readiness probes, Circuit Breakers (Resilience4j), and Kafka retry/DLQ topics.
- **Data Consistency**:
  - **Strong Consistency (ACID)** inside service boundaries: stock reservation (`inventory`), order state transition (`orders`), payment ledger (`payments`), coupon usage counters (`discounts`), GST sequential invoice numbers (`invoices`).
  - **Eventual Consistency** across service boundaries via Kafka events + Transactional Outbox + Idempotent Consumers (`notifications`, `reporting`, `audit`, `loyalty`).
- **Security & Compliance**:
  - OWASP Top 10 mitigations, Argon2id/BCrypt password hashing, RS256 asymmetric JWT signing (Auth signs with private key; Gateway & services verify with public JWKS), Redis token revocation blacklist.
  - PCI-DSS scope minimization: zero storage of raw PAN/card numbers/CVV; payment provider tokens & server-side webhook signature verification only.
  - Indian GST compliance: HSN/SAC codes, intra-state CGST+SGST vs inter-state IGST calculation, sequential financial-year invoice numbering, credit/debit notes.
- **Performance Targets**:
  - Gateway + Auth + Catalog cached reads: p95 < 50 ms via Redis cache-aside & PostgreSQL Read Replicas.
  - Checkout & Stock Reservation transaction: p95 < 250 ms under pessimistic/optimistic concurrency control.

---

## 3. High-Level System Architecture Diagram

```mermaid
flowchart TB
    subgraph Clients["Clients (Web Storefront / Admin Dashboard / POS Terminals)"]
        WEB["React 19 + Vite Admin & Storefront"]
        POS["POS Terminal Client"]
        MOBILE["Mobile / External APIs"]
    end

    subgraph Edge["Edge & Ingress Layer"]
        NGINX["Nginx Load Balancer\nTLS Termination, Gzip, Health Checks, Edge Rate Limit"]
        GW["Spring Cloud API Gateway (:8080)\nJWT RS256 Verification, Redis Rate Limiter,\nCorrelation ID, Circuit Breaker, WS Proxy"]
        CFG["Spring Cloud Config Server (:8888)\nExternalized Config Repository"]
    end

    subgraph CoreServices["Core & Identity Microservices (Stateless Replicas)"]
        AUTH["Auth Service (:8081)"]
        USER["User Mgmt (:8082)"]
        STORE["Store Mgmt (:8083)"]
        CAT["Category Mgmt (:8085)"]
        PROD["Product Catalog (:8084)"]
        CUST["Customer Mgmt (:8092)"]
    end

    subgraph CommerceServices["Inventory, Procurement & Order Saga Services"]
        WH["Warehouse Mgmt (:8087)"]
        INV["Inventory Mgmt (:8086)"]
        SUP["Supplier Mgmt (:8088)"]
        PO["Purchase Mgmt (:8089)"]
        CART["Cart Service (:8093)"]
        DISC["Discount & Coupon (:8094)"]
        ORD["Order & POS Service (:8090)"]
        PAY["Payment Service (:8091)"]
    end

    subgraph SupportServices["Billing, Real-Time, Analytics & Audit Services"]
        INV_BILL["Invoice & GST Billing (:8096)"]
        NOTIF["Notification & WebSocket (:8095)"]
        REP["Reporting & Analytics (:8097)"]
        AUDIT["Audit Log Service (:8098)"]
    end

    subgraph EventBus["Asynchronous Event Backbone"]
        KAFKA["Apache Kafka Cluster\nDomain Topics + Retry Topics + DLQ"]
    end

    subgraph DataLayer["Persistence, Caching & Storage Layer"]
        PG_PRI[("PostgreSQL Primary\n18 Logical Service DBs\n(Write Operations)")]
        PG_REP[("PostgreSQL Read Replica\nStreaming WAL Replication\n(Read-Only Queries & BI)")]
        REDIS[("Redis Cluster\nCache-Aside, Rate Limits,\nRevoked JTIs, Carts, Locks")]
        S3[("MinIO / AWS S3\nProduct Galleries, PDF Invoices,\nCSV/Excel Imports, Reports")]
    end

    subgraph Observability["Observability & CI/CD"]
        PROM["Prometheus + Grafana"]
        OS["OpenSearch + FluentBit"]
        OTEL["OpenTelemetry Collector"]
    end

    WEB & POS & MOBILE -->|"HTTPS / WSS"| NGINX
    NGINX --> GW
    CFG -.->|"Config Bootstrap"| GW & CoreServices & CommerceServices & SupportServices

    GW --> CoreServices & CommerceServices & SupportServices
    GW -->|"WSS /ws/**"| NOTIF

    ORD -->|"Sync REST + Idempotency"| INV & DISC & PAY
    PO -->|"Sync REST"| SUP & INV
    CART -->|"Sync REST"| PROD & INV & DISC

    CoreServices & CommerceServices & SupportServices -->|"Outbox Events"| KAFKA
    KAFKA -->|"Consume Events"| INV & ORD & CUST & INV_BILL & NOTIF & REP & AUDIT

    CoreServices & CommerceServices & SupportServices -->|"Writes"| PG_PRI
    PG_PRI -->|"WAL Streaming"| PG_REP
    CoreServices & CommerceServices & SupportServices -->|"Read-Only Routes"| PG_REP

    GW & AUTH & PROD & CAT & STORE & CART & DISC --> REDIS
    PROD & INV_BILL & REP --> S3

    CoreServices & CommerceServices & SupportServices -.->|"/actuator/prometheus & OTLP"| PROM & OTEL & OS
```

---

## 4. Microservice Boundaries & Ownership Matrix

To avoid distributed monolith anti-patterns while preserving clean separation of responsibilities, each service owns a dedicated database, publishes domain events through its outbox, and communicates synchronously **only** where immediate interactive validation is mandatory (e.g., cart price lookup, synchronous stock reservation during checkout, payment intent initialization).

| # | Service | Port | Owned Database | Redis Usage | S3 Usage | Primary Synchronous Dependencies |
|---|---|---|---|---|---|---|
| 1 | `api-gateway` | 8080 | None | Rate limits, revoked JWTs | No | Routes to services 2–19; fetches JWKS from `auth-service` |
| 2 | `auth-service` | 8081 | `storesphere_auth` | Revoked tokens, OTP/login throttling, session metadata | No | `user-management-service` (user profile bootstrap) |
| 3 | `user-management-service` | 8082 | `storesphere_users` | Permission cache (`user:{id}:perms`) | Avatars | `store-management-service` (validate store IDs) |
| 4 | `store-management-service` | 8083 | `storesphere_stores` | Store config & operating hours cache | Store logos | None |
| 5 | `product-catalog-service` | 8084 | `storesphere_catalog` | Product detail & SKU price cache | Product galleries, CSV imports | `category-management-service`, `store-management-service` |
| 6 | `category-management-service` | 8085 | `storesphere_categories` | Category tree & brand cache | Category icons | None |
| 7 | `inventory-management-service` | 8086 | `storesphere_inventory` | Stock availability cache (`inv:{store}:{sku}`), transfer lock | Reconciliation exports | `store-management-service`, `warehouse-management-service` |
| 8 | `warehouse-management-service` | 8087 | `storesphere_warehouse` | Bin occupancy cache | Warehouse docs | `store-management-service` |
| 9 | `supplier-management-service` | 8088 | `storesphere_suppliers` | Supplier rating cache | KYC docs | None |
| 10 | `purchase-management-service` | 8089 | `storesphere_purchases` | Draft PO lock | PO/GRN PDFs | `supplier-management-service`, `product-catalog-service`, `inventory-management-service` |
| 11 | `order-management-service` | 8090 | `storesphere_orders` | Idempotency keys, POS shift cache | Shipping labels | `inventory-management-service`, `discount-coupon-service`, `payment-service`, `store-management-service` |
| 12 | `payment-service` | 8091 | `storesphere_payments` | Idempotency key cache, webhook dedup | Settlement reports | External: Razorpay API / Stripe API |
| 13 | `customer-management-service` | 8092 | `storesphere_customers` | Loyalty tier cache | Feedback attachments | None (mostly event-driven updates from Orders) |
| 14 | `cart-service` | 8093 | `storesphere_cart` | Primary active shopping cart hash | No | `product-catalog-service`, `inventory-management-service`, `discount-coupon-service` |
| 15 | `discount-coupon-service` | 8094 | `storesphere_discounts` | Active promo rules cache, atomic usage guard | No | None |
| 16 | `notification-service` | 8095 | `storesphere_notifications` | WebSocket user-session registry (pub/sub) | Email attachments | External: SMTP / SES / SMS gateway |
| 17 | `invoice-billing-service` | 8096 | `storesphere_invoices` | Tax rule cache | Generated GST PDFs | `store-management-service`, `order-management-service` |
| 18 | `reporting-analytics-service` | 8097 | `storesphere_reporting` | Dashboard KPI snapshot cache (TTL 60s) | Exported PDF/Excel reports | Queries Read Replicas + consumes Kafka events |
| 19 | `audit-log-service` | 8098 | `storesphere_audit` | None | Cold archive exports | Consumes `audit.events.v1` + sync fallback endpoint |
| — | `config-server` | 8888 | None | None | No | Serves externalized config to all services |

---

## 5. Key Distributed Flows & Saga Architecture

### 5.1 E-Commerce Order, Stock Reservation & Payment Saga

```mermaid
sequenceDiagram
    autonumber
    actor Customer
    participant GW as API Gateway
    participant ORD as Order Service
    participant INV as Inventory Service
    participant DISC as Discount Service
    participant PAY as Payment Service
    participant PGW as Razorpay / Stripe
    participant KAFKA as Kafka Event Bus
    participant BILL as Invoice Service
    participant NOTIF as Notification / WS

    Customer->>GW: POST /api/v1/orders (Idempotency-Key)
    GW->>ORD: Forward authenticated request
    ORD->>INV: POST /internal/inventory/reserve (orderId, items)
    Note over INV: SELECT ... FOR UPDATE on inventory_items<br/>Prevents overselling & negative stock
    INV-->>ORD: Reservation Confirmed (reservationId, expiresAt)
    ORD->>DISC: POST /internal/coupons/lock (couponCode, orderId)
    DISC-->>ORD: Discount Applied
    ORD->>PAY: POST /internal/payments/intents (orderId, amount, Idempotency-Key)
    PAY->>PGW: Create Razorpay Order / Stripe PaymentIntent
    PGW-->>PAY: Provider Order ID + Client Secret
    PAY-->>ORD: Payment Pending
    ORD->>KAFKA: Outbox -> OrderCreatedEvent (PENDING_PAYMENT)
    ORD-->>Customer: 201 Created (orderId, paymentClientPayload)

    PGW->>GW: POST /api/v1/payments/webhooks/razorpay (Signature Header)
    GW->>PAY: Verify HMAC-SHA256 Signature Server-Side
    PAY->>PAY: Persist PaymentCaptured (Idempotent webhook_event_id)
    PAY->>KAFKA: Outbox -> PaymentConfirmedEvent
    KAFKA-->>ORD: PaymentConfirmedEvent
    ORD->>ORD: Transition PENDING_PAYMENT -> PAYMENT_CONFIRMED -> PROCESSING
    ORD->>KAFKA: Outbox -> OrderConfirmedEvent
    KAFKA-->>INV: Commit Stock Reservation (Deduct On-Hand, Release Reserved)
    KAFKA-->>DISC: Finalize Coupon Redemption
    KAFKA-->>BILL: Generate GST Invoice PDF -> S3
    KAFKA-->>NOTIF: Push WebSocket Event to Store Dashboard + Email Customer
```

### 5.2 Compensating Rollback Flow (Payment Failed / Expired / Cancelled)
1. If Razorpay/Stripe sends `payment.failed` OR a scheduled outbox/timeout sweeper detects an expired `PENDING_PAYMENT` reservation (default 15 minutes):
   - `Order Service` transitions `PENDING_PAYMENT` → `CANCELLED` and emits `OrderCancelledEvent`.
   - `Inventory Service` consumes `OrderCancelledEvent`, marks `stock_reservations.status = RELEASED`, and increments `available_quantity` atomically.
   - `Discount Service` releases locked coupon redemption quota.
   - `Notification Service` notifies customer and updates store dashboard via WebSocket.
2. If an already-paid order is cancelled before `SHIPPED`:
   - `Order Service` transitions to `CANCELLED` → `Payment Service` executes idempotent provider refund → `Invoice Service` issues a GST **Credit Note** → `Inventory Service` restocks items.

### 5.3 Order State Machine (Strict Transitions)

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PENDING_PAYMENT: Checkout Initiated
    CREATED --> PAYMENT_CONFIRMED: POS Cash Settled
    CREATED --> CANCELLED: Pre-Payment Abort
    PENDING_PAYMENT --> PAYMENT_CONFIRMED: Webhook Verified
    PENDING_PAYMENT --> CANCELLED: Payment Failed / Timeout
    PAYMENT_CONFIRMED --> PROCESSING: Store Accepted
    PAYMENT_CONFIRMED --> CANCELLED: Cancelled Before Packing
    PROCESSING --> READY_FOR_PICKUP: Packed (BOPIS / POS)
    PROCESSING --> SHIPPED: Dispatched with AWB
    PROCESSING --> CANCELLED: Cancelled Before Dispatch
    READY_FOR_PICKUP --> DELIVERED: Customer Picked Up
    SHIPPED --> DELIVERED: POD Confirmed
    DELIVERED --> RETURN_REQUESTED: Return Opened (within window)
    RETURN_REQUESTED --> RETURNED: QC Passed & Restocked
    RETURNED --> REFUNDED: Refund Settled & Credit Note Issued
    CANCELLED --> REFUNDED: If Previously Paid
```

Every transition is guarded by an explicit `EnumMap<OrderStatus, Set<OrderStatus>>` state transition matrix; invalid transitions return `409 Conflict` (`INVALID_ORDER_STATE_TRANSITION`).

---

## 6. Avoiding Unnecessary Distributed Complexity

1. **Service Discovery via DNS/Kubernetes**: Instead of running stateful Eureka servers (another cluster to maintain), Docker Compose DNS and Kubernetes `ClusterIP` Services provide zero-config DNS load balancing, paired with Spring Cloud LoadBalancer and Resilience4j.
2. **Logical Database Isolation on Shared HA Cluster (Dev/Mid-Scale) -> Dedicated Instances (High-Scale)**: All 18 stateful services use distinct database schemas/credentials (`storesphere_<service>`), preserving strict bounded-context ownership while keeping local/staging Docker resource footprint manageable.
3. **Synchronous vs. Asynchronous Discipline**: Never chain >2 synchronous hops in a single HTTP request. Fan-out notifications, audit logging, loyalty points, analytics rollups, and PDF invoice generation are strictly asynchronous over Kafka.
