# Sahara Bazaar ERP — Go-Live Runbook (AWS)

**Status:** ready to execute · **Target cloud:** AWS (per approved stack) · **Rule:** old data is never touched — the ERP goes on its **own fresh database**.

This runbook takes the ERP from "coding-ready" to "live on AWS" in a controlled, reversible way. Follow the stages in order. Nothing here deletes or connects to your existing website, control-center, Associates, Enviro or PG systems.

---

## 0. What gets created (all brand-new, isolated)

| Layer | AWS service | Notes |
|-------|-------------|-------|
| Network | VPC (2 public + 2 private subnets, 2 AZ) | Dedicated to the ERP |
| Database | **RDS PostgreSQL 16** (private) | **New, empty** — migrations only CREATE |
| Cache | ElastiCache Redis 7 (private) | |
| Backend image | ECR repository | Spring Boot container |
| Backend runtime | ECS Fargate + Application Load Balancer | `api.saharabazaar.co.in` |
| ERP Admin web | S3 + CloudFront | `erp.saharabazaar.co.in` |
| Order Portal web | S3 + CloudFront | `order.saharabazaar.co.in` |
| Secrets | AWS Secrets Manager | DB password, Redis auth, OIDC |
| TLS | ACM certificates | one per hostname |

**None of this overlaps your current infrastructure.** New AWS account (or a new, separate VPC in your existing account) is recommended.

---

## 1. Prerequisites (one-time, your side)

1. An AWS account with admin access, and the **AWS CLI** signed in (`aws configure`).
2. **Terraform ≥ 1.6** installed.
3. **Docker** installed (to build the backend image).
4. The ERP domain/subdomains you want (defaults assume `saharabazaar.co.in`):
   - `api.saharabazaar.co.in` (backend)
   - `erp.saharabazaar.co.in` (admin)
   - `order.saharabazaar.co.in` (customer order portal)
5. An **OIDC identity provider** for staff login (the backend is an OAuth2 resource server). Options: AWS Cognito (simplest on AWS), Keycloak, or Auth0. You only need its **issuer URL**.

> You run these on a machine with AWS access. I prepared everything so each step is a single command.

---

## 2. Stage A — Provision infrastructure (Terraform)

```bash
cd infra/aws/terraform
cp terraform.tfvars.example terraform.tfvars   # edit: region, domain, db name
terraform init
terraform plan      # review — should be all "create", zero "destroy"
terraform apply     # type: yes
```

This creates the VPC, **a new empty RDS Postgres 16**, Redis, ECR, ALB, ECS service (0 tasks until the image is pushed), S3+CloudFront, and Secrets Manager entries. Outputs (DB endpoint, ECR URL, CloudFront IDs, ALB DNS) print at the end and are also in `terraform output`.

**Safety:** `terraform plan` must show only additions. If it ever shows a `destroy`, stop and review — your fresh ERP stack should only ever create.

---

## 3. Stage B — Backup first (only relevant if you ever point at an existing DB)

For a brand-new RDS there is nothing to back up yet. **But the rule is backup-before-cutover**, so once you later import opening data and before any re-import or cutover:

```bash
infra/aws/scripts/01_backup.sh      # takes an RDS snapshot + pg_dump to S3
```

Automated daily snapshots are enabled on the RDS instance by Terraform (7-day retention).

---

## 4. Stage C — Build & push the backend, run migrations

```bash
infra/aws/scripts/02_build_push_backend.sh   # docker build + push to ECR
infra/aws/scripts/03_migrate.sh              # runs Flyway V001..V015 on the NEW RDS
```

`03_migrate.sh` runs the backend container once with the migration profile. Flyway applies **only CREATE** statements (15 migrations) to the empty database. No existing data anywhere is affected.

Then scale the ECS service up:

```bash
aws ecs update-service --cluster sahara-erp --service backend --desired-count 2
```

Health check: `https://api.saharabazaar.co.in/actuator/health` → `{"status":"UP"}`.

---

## 5. Stage D — Deploy the two web apps

```bash
infra/aws/scripts/04_deploy_web.sh           # builds both Next apps, syncs to S3, invalidates CloudFront
```

- ERP Admin → `https://erp.saharabazaar.co.in`
- Order Portal → `https://order.saharabazaar.co.in`

Each app's production API base URL is injected from `infra/aws/env/web.prod.env` (points at `api.saharabazaar.co.in`).

---

## 6. Stage E — DNS & TLS

ACM certificates are requested by Terraform; validate them by adding the CNAME records it outputs (at your DNS host). Then point the hostnames:

| Host | Record | Value |
|------|--------|-------|
| `api` | CNAME/ALIAS | ALB DNS name (output `alb_dns_name`) |
| `erp` | CNAME/ALIAS | CloudFront domain (output `admin_cdn_domain`) |
| `order` | CNAME/ALIAS | CloudFront domain (output `portal_cdn_domain`) |

> Your existing `www.saharabazaar.co.in` website records are **not changed** — you only add new `api`/`erp`/`order` records.

---

## 7. Stage F — Smoke test & data import

```bash
infra/aws/scripts/05_smoke.sh     # hits health, lists products, creates a test order, checks ledger
```

Then import opening master data (products, suppliers, opening stock) per Blueprint §17 using the admin import or a one-off SQL load into the **new** DB. This is an *insert*, never a delete.

---

## 8. Parallel run & cutover

1. Keep your **current systems running** as usual.
2. Run the ERP in parallel on the new stack; staff verify billing, stock, reports for a few days.
3. Only when you are satisfied, switch day-to-day use to the ERP. No hard cutover of data is required because it is a separate system with its own DB.

---

## 9. Rollback

```bash
infra/aws/scripts/99_rollback.sh      # scales backend to 0, or restores a snapshot
```

Because the ERP is isolated, "rollback" simply means stop using the new stack and keep using your current systems. Nothing to undo on the old side.

---

## 10. Monthly / weekly operations (your stated preference)

- Updates are **batched** and **versioned** (see `CHANGELOG.md`), shipped only on your go-ahead.
- Backend: new image tag → `02_build_push_backend.sh` → ECS rolling deploy.
- Web: `04_deploy_web.sh` re-syncs and invalidates the CDN.
- DB changes ship as new Flyway `V###__*.sql` migrations (forward-only).

---

### Cost note (rough, ap-south-1 Mumbai, idle-to-light)
Small Fargate (2×0.5vCPU), RDS `db.t4g.micro`, Redis `cache.t4g.micro`, CloudFront, ALB ≈ **$70–110/month** at low traffic. Scale instance sizes in `terraform.tfvars` as volume grows. All sizes are variables — nothing hard-coded.
