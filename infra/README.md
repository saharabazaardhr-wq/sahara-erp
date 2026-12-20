# Infrastructure — Sahara Bazaar ERP (AWS)

> Coding-ready plan. Nothing is provisioned until approved. Cloud accounts,
> domains, certificates, payment-provider and messaging accounts must be owned
> by Sahara Bazaar (Blueprint §20).

## Local development
`docker-compose.yml` runs PostgreSQL 16 + Redis 7 for local backend dev:
```
cd infra && docker compose up -d
# backend: cd ../backend && mvn spring-boot:run   (uses .env.example defaults)
```

## Target AWS architecture
| Concern | Service |
|---------|---------|
| Backend runtime | ECS Fargate (or EKS) running the Spring Boot container |
| Database | Amazon RDS for PostgreSQL 16 (Multi-AZ) |
| Cache | Amazon ElastiCache for Redis |
| Object storage | Amazon S3 (receipts, evidence photos, bill files, exports) |
| Ingress / TLS | Application Load Balancer + ACM certificates |
| Identity | OIDC provider (Cognito or Keycloak on ECS) for OAuth2 tokens |
| Web (ERP admin, Order portal) | Next.js on Amplify / ECS / S3+CloudFront |
| Secrets | AWS Secrets Manager / SSM Parameter Store (no secrets in code, §12) |
| Observability | CloudWatch logs + metrics; Actuator/Prometheus scrape |
| Backups / DR | RDS automated backups + snapshots; tested restore (§12, §16) |

## Environments
`dev` → `staging` → `production`, promoted through CI with migration gates.
Flyway runs on backend startup; destructive changes require review.

## Decisions pending (Blueprint §21)
Region, single-AZ vs Multi-AZ at launch, OIDC choice (Cognito vs Keycloak),
domain & certificate ownership, payment-provider sandbox/live keys.
