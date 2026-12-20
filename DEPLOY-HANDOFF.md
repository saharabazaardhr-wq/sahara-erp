# Sahara Bazaar ERP — Go-Live Hand-off (10 minutes)

Everything is built and ready. Only two steps remain, both needing server/DNS access.

## Server (already created + secured)
- **IP:** `191.215.57.252`  ·  Ubuntu 24.04 + Docker  ·  KVM 4 (Hostinger, Mumbai)
- **Login:** `root@191.215.57.252` — use the **root password** Mohit has, via
  **hPanel → VPS → Browser terminal** (no SSH client needed), or SSH with it.
- Firewall is on (ports 22/80/443 open). Weekly backups on.

## Step 1 — Deploy the app (on the server)
Get this project onto the server and run the one script.

**Option A — upload the zip** (from a computer that has the `sahara-erp` zip):
```bash
scp sahara-erp.zip root@191.215.57.252:/opt/
# then, in the server terminal:
cd /opt && apt-get update && apt-get install -y unzip && unzip -o sahara-erp.zip
cd sahara-erp/deploy/vps && ./deploy.sh
```

**Option B — if you put the project in a Git repo:**
```bash
cd /opt && git clone <your-repo-url> sahara-erp
cd sahara-erp/deploy/vps && ./deploy.sh
```

`deploy.sh` generates secure passwords, builds the images **on the server**
(it has fast internet), and starts: PostgreSQL + Redis + backend + both websites + Caddy
(automatic SSL). First build ~5–10 min. The backend creates its database tables on first boot.

Check:
```bash
docker compose -f /opt/sahara-erp/deploy/vps/docker-compose.yml ps
curl -s localhost:8080/actuator/health   # {"status":"UP"}
```

## Step 2 — DNS (at wherever saharabazaar.co.in DNS is managed)
Add three **A records**, all pointing to the server:

| Host | Type | Value | TTL |
|------|------|-------|-----|
| `api` | A | `191.215.57.252` | 300 |
| `erp` | A | `191.215.57.252` | 300 |
| `order` | A | `191.215.57.252` | 300 |

(Leave `www` / existing records unchanged.)

Once DNS resolves, Caddy fetches SSL automatically and these go live:
- **https://erp.saharabazaar.co.in** — staff admin
- **https://order.saharabazaar.co.in** — customer order portal
- **https://api.saharabazaar.co.in** — backend API

## Notes
- Nothing here is destructive — it's a fresh server; migrations only CREATE tables.
- Staff login uses the existing AWS Cognito pool (already set up).
- Full details: `deploy/vps/README.md` in this project.
