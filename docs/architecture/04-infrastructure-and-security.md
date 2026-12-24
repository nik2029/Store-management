# StoreSphere — Infrastructure, Scalability & Security Architecture

## 1. Load Balancing, High Availability & Graceful Shutdown

1. **Nginx Edge Reverse Proxy & Load Balancer**:
   - Terminates TLS 1.3/1.2 (`HTTPS/WSS`), injects `X-Forwarded-*` and `X-Real-IP` headers, enforces edge connection/request-rate limits, serves frontend static bundle (or proxies Vite dev server), and load-balances across `api-gateway` instances (`least_conn`, active health probes via `/actuator/health/readiness`, `proxy_read_timeout 3600s` for WebSockets).
   - Blocks external access to `/internal/**` and `/actuator/**` (Actuator exposed only on internal Docker/K8s network to Prometheus).
2. **Graceful Shutdown**:
   - All Spring Boot services configure `server.shutdown=graceful` with `spring.lifecycle.timeout-per-shutdown-phase=30s`.
   - Kubernetes `preStop` sleep hooks allow Endpoints/Nginx health checks to drain in-flight HTTP/Kafka consumers cleanly before SIGTERM completes.

---

## 2. Caching, Distributed Rate Limiting & Locking (Redis)

| Use Case | Key Pattern | TTL / Policy | Invalidation |
|---|---|---|---|
| Product Catalog Cache | `cat:prod:{id}`, `cat:sku:{sku}` | 15 min | Evicted on `CatalogUpdatedEvent` |
| Category Tree Cache | `cat:tree:active` | 30 min | Evicted on category mutation |
| Store Profile & Hours | `store:cfg:{storeId}` | 10 min | Evicted on `StoreUpdatedEvent` |
| Active Shopping Cart | `cart:{userOrGuestId}` | 7 days sliding | Synced asynchronously to `storesphere_cart` |
| JWT Revocation Blacklist | `auth:revoked:{jti}` | Remaining JWT TTL | Added on logout / password reset / role revoke |
| User Permission Version | `auth:permver:{userId}` | 1 hour | Incremented on role/store change |
| Gateway Rate Limiting | `rl:{policy}:{key}` | Token bucket (1s/1m) | Redis Lua script (`RequestRateLimiter`) |
| Distributed Locks | `lock:coupon:{code}`, `lock:job:{name}` | 10s lease | Released on `finally` / Redisson watchdog |

### Rate-Limiting Tiers (API Gateway + Redis)
- **Global IP Limit**: 200 req/min burst 400 per IP.
- **Authenticated User Limit**: 600 req/min burst 1000 per `userId`.
- **Login Brute-Force Shield**: 5 req/min burst 10 per IP+email + account exponential lock in `auth-service`.
- **OTP / Password Reset Throttling**: 3 req/10 min per email/IP.
- **Payment Initiation Limit**: 15 req/min per `userId`.

---

## 3. Security Architecture (OWASP Top 10 & PCI/GST Compliance)

- **Authentication**: RS256 signed short-lived JWT access tokens (15 min) + opaque cryptographically random Refresh Tokens (SHA-256 hashed in DB, 7-day TTL) with **Refresh Token Rotation & Family Reuse Detection** (if an already-rotated token is presented, the entire token family is immediately revoked and logged as a security incident).
- **Password Hashing**: `BCryptPasswordEncoder(12)` (or Argon2id via `spring-security-crypto` + `bouncy-castle`).
- **Injection & XSS Defense**: Parameterized JPA/Hibernate & native queries, strict Bean Validation (`@Valid`), sort-column allowlisting, strict Content-Security-Policy (`default-src 'self'`), `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, CORS allowlist (never `*` with credentials).
- **CSRF Strategy**: Stateless Bearer JWT APIs disable cookie-based CSRF; if cookie-bound refresh tokens are used in browser mode, `SameSite=Strict; HttpOnly; Secure` + Double-Submit CSRF token / Origin check is enforced on `/auth/refresh`.
- **Secrets Management**: Zero secrets committed to Git. `.env.example` provides placeholders; production injects secrets via Kubernetes Secrets / External Secrets Operator / Vault.
- **File Upload Security**: Presigned S3/MinIO URLs + Apache Tika magic-byte MIME validation (allow JPEG, PNG, WebP, PDF, CSV, XLSX only; reject executables/SVG scripts), max size 10 MB, randomized UUID object keys.
- **Data Masking**: `DataMasker` masks emails (`a***@domain.com`), phones (`******7890`), tokens, PAN/GSTINs in logs and `audit-log-service` snapshots.

---

## 4. Observability Architecture

```mermaid
flowchart LR
    APP["Spring Boot Services (1-19)"]
    APP -->|"/actuator/prometheus"| PROM["Prometheus"]
    PROM --> GRAF["Grafana Dashboards\n(JVM, HTTP p95, HikariCP,\nReplica Lag, Kafka Lag, Redis)"]
    APP -->|"OTLP gRPC :4317"| OTEL["OpenTelemetry Collector"]
    APP -->|"Structured JSON + CorrelationId"| LOG["FluentBit -> OpenSearch"]
```

- **Exporters**: `postgres-exporter` (Primary + Replica lag metrics), `redis-exporter`, `kafka-exporter` all scraped by Prometheus.
- **Health Checks**: Every service exposes `/actuator/health/liveness` and `/actuator/health/readiness` (`management.endpoint.health.probes.enabled=true`).

---

## 5. CI/CD & Deployment Pipeline

```mermaid
flowchart LR
    PR["Pull Request / Push"] --> BUILD["Maven Build & Unit Tests\nFrontend Lint & Typecheck"]
    BUILD --> IT["Testcontainers Integration Tests\n(Postgres, Redis, Kafka)"]
    IT --> SAST["Static Analysis & Dependency Scan\n(SpotBugs / OWASP / npm audit)"]
    SAST --> IMG["Build Multi-Stage Docker Images\n+ Trivy Container Vulnerability Scan"]
    IMG --> REG["Push to GHCR / Container Registry"]
    REG --> STG["Deploy to Staging K8s\n+ Smoke & k6 Load Checks"]
    STG -->|"Manual Approval Gate"| PROD["Controlled Production Rollout\n(Rolling / Canary + Auto-Rollback)"]
```
