# sahara-supabase-vps

Self-hosted Supabase for the **Sahara Bazaar Control Center**, on the Hostinger VPS
(KVM 4, Mumbai). Migrated off Supabase cloud (project `sahara-bazaar-control-center`).

## How it works
- No host bind-mounts (deployed via Hostinger Docker Manager), so all config is
  **baked into custom images** built by GitHub Actions → GHCR:
  - `sahara-sb-db` — Postgres 17.6.1.136 + Supabase init SQL (roles, jwt, realtime, webhooks, …)
  - `sahara-sb-envoy` — API gateway (Envoy) + routes
  - `sahara-sb-realtime` — Realtime + entrypoint
  - `sahara-sb-functions` — Edge runtime + functions
- Official images used directly: `gotrue` (auth), `postgrest` (rest), `storage-api`,
  `imgproxy`, `postgres-meta`.
- `docker-compose.images.yml` is the deployed stack (project name `supabase`).
- **Secrets are NOT in this repo.** They are passed to Docker Manager's `environment`
  at deploy time (JWT secret, anon/service keys, DB password, dashboard creds).
- Omitted in Phase 0: `studio`, `supavisor` (pooler). Added later if needed.

## Pinned versions
From the official self-host template (supabase/supabase/docker), Dec 2026.

## Status
Phase 0 — stand up the stack. Data migration (Phase 1), edge functions (Phase 2),
and the Next.js app (Phase 3) follow. Supabase cloud is kept running as rollback.
