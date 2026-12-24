# StoreSphere — Project Folder Structure

```text
Store-management/
├── .github/
│   └── workflows/
│       └── ci-cd.yml                          # GitHub Actions CI/CD pipeline (build, test, static scan, Trivy, deploy/rollback)
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties           # Maven 3.9.16 wrapper configuration
├── docs/
│   ├── api/
│   │   └── openapi-storesphere-v1.yaml        # OpenAPI 3.1 contract specification
│   └── architecture/
│       ├── 01-system-architecture.md          # Requirements, C4/Mermaid architecture, 19 service boundaries, Sagas
│       ├── 02-database-design.md              # Primary/Replica topology, ER diagrams, Outbox & Flyway rules
│       ├── 03-api-and-event-contracts.md      # REST conventions, RBAC matrix, endpoint inventory, Kafka & WS contracts
│       ├── 04-infrastructure-and-security.md  # Load balancing, Redis, S3, OWASP Top 10, Observability, K8s
│       ├── 05-implementation-roadmap.md       # Phased delivery roadmap
│       └── 06-project-structure.md            # Monorepo layout reference
├── infrastructure/
│   ├── config-repo/                           # Spring Cloud Config externalized YAML configs
│   │   ├── application.yml                    # Shared Actuator, OTel, JSON logging, Graceful shutdown defaults
│   │   └── api-gateway.yml                    # Gateway routes, Redis rate limits, Circuit Breaker & CORS
│   ├── docker/
│   │   └── docker-compose.infra.yml           # Local/staging stack (PG Primary+Replica, Redis, Kafka, MinIO, Nginx, Prom/Grafana, OpenSearch)
│   ├── postgres/
│   │   ├── primary/
│   │   │   ├── init-databases.sh              # Creates 18 isolated service DBs, least-privilege roles & replication user
│   │   │   └── postgresql.conf                # WAL streaming replication settings
│   │   └── replica/
│   │       └── init-replica.sh                # pg_basebackup streaming replica bootstrap
│   ├── nginx/
│   │   └── nginx.conf                         # Edge load balancer, TLS/proxy headers, WebSocket upgrade, health check, internal block
│   ├── observability/
│   │   ├── prometheus/
│   │   │   └── prometheus.yml                 # Scrape configs for Gateway, Microservices, Postgres, Redis, Kafka
│   │   └── grafana/
│   │       └── provisioning/
│   │           └── datasources/
│   │               └── prometheus.yml         # Auto-provisioned Prometheus datasource
│   └── k8s/
│       └── base/
│           ├── namespace.yaml
│           ├── common-configmap.yaml
│           ├── common-secrets.example.yaml
│           ├── config-server.yaml             # Deployment, Service, Probes, Resource limits
│           ├── api-gateway.yaml               # Deployment, Service, HPA, Probes, Resource limits
│           └── ingress.yaml                   # TLS Ingress + WebSocket annotations
├── backend/
│   ├── storesphere-common/                    # Shared Java 21 kernel (API envelopes, RFC7807 errors, RW DataSource routing, RBAC, Masking, Events)
│   ├── config-server/                         # Service 0: Spring Cloud Config Server (:8888)
│   └── api-gateway/                           # Service 1: Spring Cloud Gateway (:8080)
│   # Future Phases add Services 2-19 under backend/:
│   # auth-service, user-management-service, store-management-service,
│   # product-catalog-service, category-management-service, inventory-management-service,
│   # warehouse-management-service, supplier-management-service, purchase-management-service,
│   # order-management-service, payment-service, customer-management-service,
│   # cart-service, discount-coupon-service, notification-service,
│   # invoice-billing-service, reporting-analytics-service, audit-log-service
├── frontend/                                  # React 19 + TypeScript + Vite + Tailwind CSS + Redux Toolkit + TanStack Query
│   ├── index.html
│   ├── package.json
│   ├── tsconfig.json
│   ├── vite.config.ts
│   └── src/
│       ├── app/                               # Redux store & typed hooks
│       ├── lib/                               # Axios API client, QueryClient, formatters
│       └── pages/                             # Architecture & system readiness shell (expanded in Phase 7)
├── .env.example
├── .gitignore
├── mvnw / mvnw.cmd
├── pom.xml                                    # Multi-module Maven parent POM
└── README.md
```
