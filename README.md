# StoreSphere — Enterprise Store Management & E-Commerce Platform

StoreSphere is a multi-tenant, multi-store **Retail Store Management, POS, Supply Chain, and E-Commerce Platform** built with **Java 21**, **Spring Boot 3.5**, **Spring Cloud 2025**, **PostgreSQL (Primary + Read Replica)**, **Redis**, **Apache Kafka**, **MinIO (S3)**, **Nginx**, **Prometheus/Grafana/OpenSearch**, **Kubernetes**, and **React + TypeScript + Vite + Tailwind CSS**.

## Architecture Documentation
- [01 - System Architecture & Bounded Contexts](docs/architecture/01-system-architecture.md)
- [02 - Database Design, Replication & ER Diagrams](docs/architecture/02-database-design.md)
- [03 - API Contracts, RBAC Matrix & Kafka Events](docs/architecture/03-api-and-event-contracts.md)
- [04 - Infrastructure, Security & Observability](docs/architecture/04-infrastructure-and-security.md)
- [05 - Phased Implementation Roadmap](docs/architecture/05-implementation-roadmap.md)

## Quick Start (Phase 1 Foundation)

### 1. Environment Setup
```bash
cp .env.example .env
# Populate local secrets in .env (never commit .env)
```

### 2. Build & Test Backend Foundation
```bash
./mvnw clean test
# On Windows PowerShell if JAVA_HOME is not globally set:
# $env:JAVA_HOME="$env:USERPROFILE\.jdks\ms-21.0.12.1"; .\mvnw.cmd test
```

### 3. Run Infrastructure Stack (Docker Compose)
```bash
docker compose -f infrastructure/docker/docker-compose.infra.yml --env-file .env up -d
```

### 4. Run Frontend Development Shell
```bash
cd frontend
npm install
npm run dev
```
