# deploy/vps — one-server stack for the Hostinger VPS

Everything for Sahara on a single VPS: **PostgreSQL** (one DB server, a database per
business), **Redis**, the **Spring Boot backend**, both **websites**, and **Caddy**
(automatic free SSL). One command brings it all up.

```
deploy/vps/
├── docker-compose.yml     # the whole stack
├── Caddyfile              # subdomain routing + auto-HTTPS
├── .env.example           # secrets template (deploy.sh fills real values)
├── deploy.sh              # one-command build + run
└── postgres/init/         # per-business database setup
```

## What runs where

| Subdomain | Serves |
|-----------|--------|
| `api.saharabazaar.co.in` | Spring Boot backend (ERP API) |
| `erp.saharabazaar.co.in` | ERP admin site (staff) |
| `order.saharabazaar.co.in` | Customer order portal |

Staff log in via the existing **AWS Cognito** pool (works from anywhere — no AWS hosting needed).

## Go-live (once the VPS is up — I normally run these for you)

1. **DNS:** point `api`, `erp`, `order` (A-records) at the VPS IP. Keep `www` as-is.
2. **Firewall:** allow 22, 80, 443.
3. **Deploy:**
   ```bash
   cd deploy/vps
   ./deploy.sh
   ```
   First build takes a few minutes (backend pulls Maven deps, sites build). The backend
   applies Flyway migrations V001–V015 to the fresh `serp` database on first boot.
4. Caddy fetches SSL automatically; the three subdomains go live over https.

## Adding the other businesses later
Each gets its **own database on this same server** (see `postgres/init/01-databases.sql`)
and its **own web container + Caddy block** (templates are in `docker-compose.yml` and
`Caddyfile`). One server, one backup, one bill.

## Data safety
- Postgres data lives in the `pgdata` Docker volume (survives restarts/redeploys).
- Migrations only CREATE — nothing is dropped.
- Set up nightly `pg_dump` off-server (Hostinger KVM also includes weekly snapshots).
