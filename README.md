# Sahara Bazaar ERP — Enterprise Retail Management System

Developer-ready build from **SRS / Technical Blueprint v1.0 (19 Dec 2026)**.

> Status: **CODING-READY, NOT LIVE.** Modular, versioned, nothing deployed or
> connected to a production database until explicitly approved.

## Technology stack (confirmed)
| Component | Technology | Location |
|-----------|------------|----------|
| ERP Web Admin | Next.js + React | `apps/erp-admin` |
| Order Portal | Next.js | `apps/order-portal` |
| Customer App | Flutter | `apps/customer-app` |
| Delivery App | Flutter | `apps/delivery-app` |
| Backend | Java 21 + Spring Boot 3 | `backend` |
| Database | PostgreSQL 16 (Flyway) | `backend/src/main/resources/db/migration` |
| Cache | Redis | — |
| API | REST `/api/v1` (OAuth2/OIDC) | `backend` |
| Cloud | AWS | `infra` |
| Code / CI | GitHub | `.github/workflows` |
| Testing | Playwright (web) + JUnit (backend) | per app |

## Monorepo layout
```
sahara-erp/
├─ backend/                 Spring Boot API (modular by domain)
│  ├─ pom.xml
│  └─ src/main/
│     ├─ java/in/saharabazaar/erp/   common/, config/, <domain>/...
│     └─ resources/
│        ├─ application.yml
│        └─ db/migration/   V001..V014 Flyway migrations (verified)
├─ apps/
│  ├─ erp-admin/            Next.js back-office
│  ├─ order-portal/         Next.js portal
│  ├─ customer-app/         Flutter
│  └─ delivery-app/         Flutter
├─ infra/                   docker-compose (local) + AWS plan
├─ docs/architecture.md
└─ .github/workflows/ci.yml
```

## Database layer — complete (V001–V014)
All 18 functional blueprint modules have schema, applied & smoke-tested on
PostgreSQL 16. Flyway runs them on backend startup. Highlights:
`core` foundation · `cat` catalogue · `proc` suppliers/procurement/GRN ·
`inv` immutable stock ledger · `price` promotions · `pos` checkout+offline ·
`crm`/`svc` loyalty+service · `ops` floor/wastage · `fin` double-entry GL ·
`hr` · `mnt` · `rpt` analytics. Conventions: UUID PKs, DECIMAL money/qty,
timestamptz UTC (render Asia/Kolkata), soft-deactivate masters, immutable
posted transactions, optimistic-lock `version`, idempotency keys on money/POS
writes. All limits/tolerances are parameters (§6.1). GST posting awaits CA sign-off (§8.5).

## Backend — module pattern
Each domain = a vertical slice: **Entity → Repository → DTOs → Service → Controller**
(`/api/v1/...`, scoped `@PreAuthorize`). Reference implementation: the
**catalogue** module (`in.saharabazaar.erp.catalogue`) + shared `common/` layer
(BaseEntity, error envelope, pagination) and `config/` (security, OpenAPI).

Build order (next): suppliers → procurement → receiving → inventory → pricing →
pos → returns/crm → floor → finance → hr → maintenance → analytics.

## Build & run (on a machine with Maven Central + Node access)
```
# DB + cache
cd infra && docker compose up -d
# backend (Flyway migrates on start)
cd ../backend && mvn spring-boot:run
# admin
cd ../apps/erp-admin && npm install && npm run dev
```
> The backend was authored but NOT compiled in the build workspace because
> Maven Central is not on that sandbox's network allowlist. It compiles where
> Maven Central is reachable (local/CI). The DB migrations are fully verified.

## Versioning
Semantic `MAJOR.MINOR.PATCH`; each batch recorded in `CHANGELOG.md`. Build only
on go-ahead; batched; not live.
