# Architecture — Sahara Bazaar ERP

## Confirmed technology stack
| Component | Technology |
|-----------|------------|
| ERP Web Admin | Next.js + React (`apps/erp-admin`) |
| Order Portal | Next.js (`apps/order-portal`) |
| Customer App | Flutter (`apps/customer-app`) |
| Delivery App | Flutter (`apps/delivery-app`) |
| Backend | Java 21 + Spring Boot 3 (`backend`) |
| Database | PostgreSQL 16 (Flyway migrations) |
| Cache | Redis |
| API | REST `/api/v1` (OAuth2/OIDC, idempotency keys) |
| Cloud | AWS (`infra`) |
| Code | GitHub (`.github/workflows` CI) |
| Testing | Playwright (web E2E) + JUnit (backend) |

## Shape
```
[Flutter customer] [Flutter delivery] [Next.js admin] [Next.js portal]
          \              |                 |               /
                     REST /api/v1 (OAuth2 bearer, JWT)
                               |
                   Spring Boot backend (modular by domain)
                     |                         |
             PostgreSQL 16 (Flyway)         Redis (cache)
                     |
     core · cat · proc · inv · price · pos · crm · svc · ops · fin · hr · mnt · rpt
```

## Backend module pattern (one package per domain)
Each domain module is built as a vertical slice:
`Entity (maps to its DB schema) → Repository → DTOs (records) → Service (txn + rules) → Controller (/api/v1/..., @PreAuthorize scopes)`.
The **catalogue** module (`in.saharabazaar.erp.catalogue`) is the reference implementation.

## Invariants carried from the data layer
- Movement/journal ledgers are append-only and authoritative; balances are projections (§8.4).
- Money `DECIMAL(18,2)`, qty `DECIMAL(18,6)`; timestamps `timestamptz` UTC, shown in Asia/Kolkata (§8.2).
- All limits/tolerances are DB parameters, never hard-coded (§6.1).
- Writes that touch money/POS carry idempotency keys (§9, §11.1).
- GST/revenue posting awaits CA sign-off (§8.5).

## Build order of backend modules (next)
catalogue ✅ → suppliers → procurement → receiving → inventory → pricing →
pos → returns/crm → floor/perishable → finance → hr → maintenance → analytics.
Then ERP-admin screens per module, then order portal, then Flutter apps.
