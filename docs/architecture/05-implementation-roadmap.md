# StoreSphere — Phased Implementation Roadmap

Each phase produces working, compiled, tested, and deployable software with zero placeholders or mock production shortcuts.

## Phase 1: Architecture, Database Design, Infrastructure & Project Initialization (Current)
- System architecture, C4/Mermaid diagrams, 19-service bounded contexts, saga design.
- Database ER diagrams, primary/read-replica strategy, outbox & Flyway conventions.
- Complete REST API contracts, RBAC matrix (11 roles), Kafka event schemas, WebSocket channels.
- Infrastructure initialization:
  - Docker Compose (`postgres-primary`, `postgres-replica`, `redis`, `kafka`, `minio`, `nginx`, `prometheus`, `grafana`, `opensearch`)
  - PostgreSQL Primary + Streaming WAL Read Replica init scripts & 18 isolated service databases
  - Nginx reverse proxy & load balancer configuration
  - Kubernetes base manifests (Namespace, ConfigMaps, Secrets template, Deployments, Services, HPA, Ingress)
  - GitHub Actions CI/CD workflow foundation
- Code initialization:
  - Maven multi-module parent `pom.xml` (Java 21 + Spring Boot 3.5.5 + Spring Cloud 2025.0.0)
  - `storesphere-common` (Response envelopes, RFC 7807 `GlobalExceptionHandler`, `BaseEntity`/`AuditableEntity`, `ReadWriteRoutingDataSource` + AOP `@ReadOnlyConnection`, RBAC enums & `UserContext`, `DataMasker`, `DomainEvent`, Sort allowlist validator + JUnit 5 tests)
  - `config-server` + `infrastructure/config-repo/` externalized configuration + tests
  - `api-gateway` (Spring Cloud Gateway, Redis rate limiters, JWT verification filter, security headers, correlation ID, fallback controller, WS route + tests)
  - `frontend/` (React 19 + TypeScript + Vite + Tailwind CSS v4 + Redux Toolkit + TanStack Query + Axios client + obsidian/violet design tokens + runnable verified app shell)

## Phase 2: Identity, Users, Stores & Warehouses
- `auth-service` (RS256 JWT + JWKS, registration, email OTP, login, refresh token rotation + family reuse detection, brute-force lock, logout revocation, password reset)
- `user-management-service` (11 roles, granular permissions, store-level assignments, multi-store staff management)
- `store-management-service` (Multi-store CRUD, open/close lifecycle, hours, store tax/pricing config, transfer allocation rules, dashboard metrics)
- `warehouse-management-service` (Warehouses, zones/bins/racks, stock allocation)
- Unit + Testcontainers integration tests for Auth, RBAC, Store isolation.

## Phase 3: Category, Product Catalog & Concurrency-Safe Inventory
- `category-management-service` (Hierarchical categories, brands, units, Redis cache + invalidation)
- `product-catalog-service` (Products, SKU/Barcode/QR generation, variants, S3/MinIO gallery upload, wholesale/retail & store pricing, HSN/GST rules, bulk CSV/Excel import/export, search/filter/sort)
- `inventory-management-service` (Real-time stock ledger, `SELECT ... FOR UPDATE` + `@Version` concurrency-safe reservation/release, stock-in/out/adjustments, batch/serial/expiry tracking, store-to-store transfers, FIFO/WAC valuation, negative stock guard, forecasting, low-stock alerts)
- Concurrency tests verifying zero overselling under parallel checkout load.

## Phase 4: Suppliers & Procurement Lifecycle
- `supplier-management-service` (Supplier KYC/GSTIN, supplier catalog, outstanding balances, supplier payments, performance metrics)
- `purchase-management-service` (Purchase Orders, multi-level approval workflow, Goods Received Notes (GRN), partial deliveries, purchase returns, integration with Inventory & Supplier ledger).

## Phase 5: Cart, Discounts, Orders, POS, Payments & GST Billing
- `cart-service` (Redis active cart + DB persistence, guest merge, live price/availability validation)
- `discount-coupon-service` (Coupons, %/fixed/BOGO/store/category/customer rules, atomic redemption lock, auto-best-offer)
- `order-management-service` (Strict 11-state FSM, Saga orchestration, partial cancellation, returns, POS billing & cash register shift open/close/reconciliation)
- `payment-service` (Razorpay India + Stripe + UPI/Card/Cash, idempotency keys, server-side HMAC webhook verification, refunds, reconciliation)
- `customer-management-service` (Profiles, multi-address book, loyalty points, membership tiers, store credit, segmentation)
- `invoice-billing-service` (Indian CGST/SGST/IGST math, tax-inclusive/exclusive, PDF invoice generation -> S3, credit/debit/refund notes, email delivery)
- Integration tests for duplicate payments, duplicate webhooks, invalid FSM transitions, GST math.

## Phase 6: Real-Time Updates, Reporting, Audit Logs & Observability
- `notification-service` (Kafka -> STOMP WebSocket real-time store updates, email/SMS dispatch, notification inbox)
- `reporting-analytics-service` (Read-replica queries + projections, daily/weekly/monthly sales, product/inventory/purchase/supplier/payment/GST/P&L/store comparison reports, PDF & Excel export)
- `audit-log-service` (Immutable masked audit log trail via Kafka + query/export APIs)
- Grafana dashboards, OpenSearch log pipelines, OpenTelemetry collector integration.

## Phase 7: Enterprise Frontend Dashboard & Storefront + E2E Verification
- Complete responsive React + TypeScript Admin Dashboard & POS/Storefront matching the obsidian & violet design system across all 21 required pages & real-time WebSocket updates.
- k6 load testing scripts, security & concurrency verification suite, complete Kubernetes overlay validation & CI/CD pipeline dry-run.
