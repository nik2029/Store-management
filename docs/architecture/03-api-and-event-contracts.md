# StoreSphere — API Contracts, RBAC Matrix & Event Schemas

## 1. REST API Design Standards

### 1.1 Base URLs & Versioning
- External clients call through Nginx / API Gateway: `https://api.storesphere.local/api/v1/<resource>`
- Internal service-to-service routes: `/internal/v1/...` (blocked at Nginx & API Gateway external ingress).

### 1.2 Standard Request Headers
| Header | Required | Purpose |
|---|---|---|
| `Authorization` | Protected endpoints | `Bearer <RS256 JWT Access Token>` |
| `X-Store-Id` | Store-scoped actions | Active store context UUID (validated against user's assigned stores) |
| `X-Correlation-ID` | Optional (auto-generated at Gateway) | End-to-end distributed trace / log correlation UUID |
| `Idempotency-Key` | `POST` checkout, payments, stock reserve, refunds | Client-generated UUID preventing duplicate mutations on network retry |

### 1.3 Standard Response Envelopes

**Success (`ApiResponse<T>`)**:
```json
{
  "success": true,
  "data": {},
  "correlationId": "9f8c1d7e-3a4b-4b2e-9a10-81c3f4a19901",
  "timestamp": "2026-12-23T14:45:00Z"
}
```

**Paginated Collection (`PagedResponse<T>`)**:
Query params: `?page=0&size=20&sort=createdAt,desc` (validated against an explicit per-controller sort-field allowlist to block property/SQL injection).
```json
{
  "success": true,
  "data": [],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 142,
    "totalPages": 8,
    "hasNext": true,
    "hasPrevious": false
  },
  "correlationId": "9f8c1d7e-3a4b-4b2e-9a10-81c3f4a19901",
  "timestamp": "2026-12-23T14:45:00Z"
}
```

**RFC 7807 Error (`ProblemDetail` / `ApiError`)**:
```json
{
  "type": "https://errors.storesphere.io/inventory/insufficient-stock",
  "title": "Insufficient Stock Available",
  "status": 409,
  "detail": "SKU 'BOLT-M8-SS' has 4 units available at Store Mumbai-01, requested 10.",
  "instance": "/api/v1/orders",
  "errorCode": "INSUFFICIENT_STOCK",
  "correlationId": "9f8c1d7e-3a4b-4b2e-9a10-81c3f4a19901",
  "timestamp": "2026-12-23T14:45:00Z",
  "fieldErrors": []
}
```

---

## 2. Role-Based & Store-Scoped Access Control (11 Roles)

| Role Code | Scope | Primary Permissions |
|---|---|---|
| `SUPER_ADMIN` | Global Platform | Full system, organizations, roles/permissions, global audit logs, health & config |
| `ORG_ADMIN` | Organization | All stores in org, org staff, org pricing/tax defaults, org reports |
| `STORE_OWNER` | Assigned Stores | Store open/close, staff assignment, store P&L, approvals, settings |
| `STORE_MANAGER` | Assigned Stores | Daily store ops, catalog pricing override, PO creation, order fulfillment, shifts |
| `INVENTORY_MANAGER` | Store / Global | Stock adjustments, transfers, batch/expiry, reconciliations, low-stock thresholds |
| `WAREHOUSE_MANAGER` | Assigned Warehouses | Warehouse bins/zones, putaway, picking, dispatch allocations to stores |
| `CASHIER` | Assigned Store POS | POS billing, cash register open/close, shift cash reconciliation, customer lookup |
| `SALES_EXECUTIVE` | Assigned Stores | Quotes, customer orders, returns initiation, discount application within cap |
| `ACCOUNTANT` | Organization / Store | GST invoices, credit/debit notes, tax reports, supplier payments, P&L exports |
| `SUPPLIER` | Supplier Portal | View assigned POs, confirm dispatch, upload invoices/ASN, view payment status |
| `CUSTOMER` | Self | Storefront browse, cart, orders, addresses, loyalty points, invoices, feedback |

JWT claims carry `sub` (userId), `orgId`, `roles`, `permissions`, `storeIds` (or `["*"]` for `SUPER_ADMIN`/`ORG_ADMIN`), `jti`, and `ver` (token version for instant store-assignment or password revocation).

---

## 3. REST Endpoint Catalog (All 19 Services)

| Service | Gateway Prefix | Core Endpoints |
|---|---|---|
| `auth-service` | `/api/v1/auth/**` | `POST /register`, `POST /login`, `POST /refresh`, `POST /logout`, `POST /logout-all`, `POST /forgot-password`, `POST /reset-password`, `POST /verify-email`, `POST /resend-otp`, `GET /sessions`, `DELETE /sessions/{id}`, `GET /.well-known/jwks.json` |
| `user-management-service` | `/api/v1/users/**`, `/api/v1/roles/**` | `GET/POST /users`, `GET/PATCH/DELETE /users/{id}`, `PUT /users/{id}/stores`, `GET/POST/PUT /roles`, `GET /permissions`, `GET /users/me` |
| `store-management-service` | `/api/v1/stores/**` | `GET/POST /stores`, `GET/PUT/DELETE /stores/{id}`, `POST /stores/{id}/open`, `POST /stores/{id}/close`, `PUT /stores/{id}/hours`, `PUT /stores/{id}/tax-config`, `GET /stores/{id}/dashboard`, `GET /stores/{id}/activity` |
| `product-catalog-service` | `/api/v1/products/**`, `/api/v1/brands/**` | `GET/POST /products`, `GET/PUT/DELETE /products/{id}`, `POST /products/{id}/archive`, `POST /products/{id}/images`, `GET /products/barcode/{code}`, `POST /products/import` (CSV/XLSX), `GET /products/export`, `PUT /products/{id}/store-pricing`, `GET/POST /brands` |
| `category-management-service` | `/api/v1/categories/**` | `GET /categories/tree`, `GET/POST /categories`, `GET/PUT/DELETE /categories/{id}`, `GET/POST /units` |
| `inventory-management-service` | `/api/v1/inventory/**` | `GET /inventory`, `POST /inventory/stock-in`, `POST /inventory/stock-out`, `POST /inventory/adjust`, `POST /inventory/reserve`, `POST /inventory/release`, `POST /inventory/transfers`, `POST /inventory/transfers/{id}/receive`, `POST /inventory/reconcile`, `GET /inventory/alerts`, `GET /inventory/valuation`, `GET /inventory/forecast`, `GET /inventory/movements` |
| `warehouse-management-service` | `/api/v1/warehouses/**` | `GET/POST /warehouses`, `GET/PUT /warehouses/{id}`, `GET/POST /warehouses/{id}/bins`, `POST /warehouses/{id}/allocations` |
| `supplier-management-service` | `/api/v1/suppliers/**` | `GET/POST /suppliers`, `GET/PUT /suppliers/{id}`, `GET/POST /suppliers/{id}/catalog`, `POST /suppliers/{id}/payments`, `GET /suppliers/{id}/ledger`, `GET /suppliers/{id}/performance` |
| `purchase-management-service` | `/api/v1/purchases/**` | `GET/POST /purchases/orders`, `POST /purchases/orders/{id}/approve`, `POST /purchases/orders/{id}/reject`, `POST /purchases/orders/{id}/grn`, `POST /purchases/returns`, `GET /purchases/history` |
| `order-management-service` | `/api/v1/orders/**`, `/api/v1/pos/**` | `GET/POST /orders`, `GET /orders/{id}`, `POST /orders/{id}/transition`, `POST /orders/{id}/cancel`, `POST /orders/{id}/partial-cancel`, `POST /orders/{id}/return`, `POST /pos/registers/{id}/shifts/open`, `POST /pos/shifts/{id}/close`, `POST /pos/checkout` |
| `payment-service` | `/api/v1/payments/**` | `POST /payments/intents`, `POST /payments/verify`, `POST /payments/cash`, `POST /payments/{id}/refund`, `GET /payments`, `POST /payments/reconcile`, `POST /payments/webhooks/razorpay`, `POST /payments/webhooks/stripe` |
| `customer-management-service` | `/api/v1/customers/**` | `GET/POST /customers`, `GET/PUT /customers/{id}`, `GET/POST/DELETE /customers/{id}/addresses`, `GET /customers/{id}/loyalty`, `POST /customers/{id}/store-credit`, `GET /customers/{id}/orders`, `POST /customers/{id}/feedback`, `GET /customers/segments` |
| `cart-service` | `/api/v1/cart/**` | `GET /cart`, `POST /cart/items`, `PATCH /cart/items/{itemId}`, `DELETE /cart/items/{itemId}`, `POST /cart/merge`, `POST /cart/apply-coupon`, `DELETE /cart` |
| `discount-coupon-service` | `/api/v1/discounts/**` | `GET/POST /discounts/coupons`, `POST /discounts/validate`, `POST /discounts/evaluate-best`, `GET/POST /discounts/promotions`, `PATCH /discounts/coupons/{id}/toggle` |
| `notification-service` | `/api/v1/notifications/**`, `/ws/**` | `GET /notifications`, `PATCH /notifications/{id}/read`, `POST /notifications/read-all`, `POST /notifications/announcements`, `WS /ws` (STOMP) |
| `invoice-billing-service` | `/api/v1/invoices/**` | `GET /invoices`, `GET /invoices/{id}`, `GET /invoices/{id}/pdf`, `POST /invoices/{id}/email`, `POST /invoices/{id}/credit-note`, `POST /invoices/{id}/debit-note`, `GET /invoices/tax-rules` |
| `reporting-analytics-service` | `/api/v1/reports/**` | `GET /reports/dashboard`, `GET /reports/sales`, `GET /reports/products`, `GET /reports/inventory`, `GET /reports/purchases`, `GET /reports/suppliers`, `GET /reports/payments`, `GET /reports/tax-gst`, `GET /reports/pnl`, `GET /reports/stores/compare`, `GET /reports/export?format=PDF\|XLSX` |
| `audit-log-service` | `/api/v1/audit-logs/**` | `GET /audit-logs`, `GET /audit-logs/{id}`, `GET /audit-logs/export` |

---

## 4. Kafka Event Contracts

### 4.1 Envelope Schema (`DomainEvent<T>`)
```json
{
  "eventId": "d1d9a4a0-10fc-4fa5-9b7a-7cf4b838e2b1",
  "eventType": "OrderConfirmedEvent",
  "eventVersion": "1.0",
  "occurredAt": "2026-12-23T14:45:01.123Z",
  "producer": "order-management-service",
  "correlationId": "9f8c1d7e-3a4b-4b2e-9a10-81c3f4a19901",
  "storeId": "3f2504e0-4f89-11d3-9a0c-0305e82c3301",
  "actorId": "b8c4e120-21ac-4c0c-9f22-1234567890ab",
  "payload": {}
}
```

### 4.2 Topic Catalog & Dead-Letter Strategy
Every primary topic pairs with `<topic>.retry` and `<topic>.dlq` via Spring Kafka `@RetryableTopic`.

| Kafka Topic | Partition Key | Producers | Consumers |
|---|---|---|---|
| `storesphere.auth.events.v1` | `userId` | `auth-service` | `notification-service`, `audit-log-service` |
| `storesphere.store.events.v1` | `storeId` | `store-management-service` | `product-catalog-service`, `notification-service`, `audit-log-service` |
| `storesphere.catalog.events.v1` | `productId` | `product-catalog-service`, `category-management-service` | `inventory-management-service`, `cart-service`, `notification-service` |
| `storesphere.inventory.events.v1` | `storeId` | `inventory-management-service` | `product-catalog-service`, `notification-service`, `reporting-analytics-service`, `audit-log-service` |
| `storesphere.purchase.events.v1` | `poId` | `purchase-management-service` | `inventory-management-service`, `supplier-management-service`, `reporting-analytics-service`, `audit-log-service` |
| `storesphere.order.events.v1` | `orderId` | `order-management-service` | `inventory-management-service`, `discount-coupon-service`, `customer-management-service`, `invoice-billing-service`, `notification-service`, `reporting-analytics-service`, `audit-log-service` |
| `storesphere.payment.events.v1` | `orderId` | `payment-service` | `order-management-service`, `invoice-billing-service`, `notification-service`, `reporting-analytics-service`, `audit-log-service` |
| `storesphere.audit.events.v1` | `actorId` | All services | `audit-log-service` |

---

## 5. WebSocket STOMP Real-Time Channels

Gateway upgrades `wss://.../ws` with JWT authentication during STOMP `CONNECT`:
- `/topic/stores/{storeId}/inventory` — Stock level deltas, low-stock & out-of-stock alerts
- `/topic/stores/{storeId}/orders` — New POS/Online orders, order status transitions
- `/topic/stores/{storeId}/payments` — Payment confirmed/failed notifications
- `/topic/stores/{storeId}/announcements` — Store/Org broadcasts
- `/user/queue/notifications` — Targeted user notifications (PO approvals, export ready, password alerts)
