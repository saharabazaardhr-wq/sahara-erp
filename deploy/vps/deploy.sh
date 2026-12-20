#!/usr/bin/env bash
# One-command deploy for the Sahara stack on a fresh Hostinger VPS (Ubuntu + Docker).
# Run from inside deploy/vps:  ./deploy.sh
set -euo pipefail
cd "$(dirname "$0")"

command -v docker >/dev/null || { echo "Docker not found. Use the 'Ubuntu 24.04 with Docker' VPS template."; exit 1; }

# 1) First run: generate strong secrets into .env (kept only on the server).
if [ ! -f .env ]; then
  echo "==> Generating .env with fresh passwords"
  DB_PW="$(openssl rand -hex 24)"
  REDIS_PW="$(openssl rand -hex 24)"
  cat > .env <<EOF
DB_USER=serp_app
DB_PASSWORD=${DB_PW}
REDIS_PASSWORD=${REDIS_PW}
OIDC_ISSUER_URI=${OIDC_ISSUER_URI:-https://cognito-idp.ap-south-1.amazonaws.com/ap-south-1_1mxjAE1JS}
API_URL=${API_URL:-https://api.saharabazaar.co.in/api/v1}
EOF
  chmod 600 .env
  echo "    .env written (keep it safe; it holds the DB/Redis passwords)."
fi

# 2) Build images (backend compiles from source; websites build as static exports).
echo "==> Building images (first build pulls dependencies; a few minutes)"
docker compose build

# 3) Start everything. The backend runs Flyway migrations V001..V015 on first boot.
echo "==> Starting the stack"
docker compose up -d

echo "==> Status"
docker compose ps
echo
echo "Backend health (give it ~60s on first boot):"
echo "  curl -fsS http://localhost:8080/actuator/health"
echo
echo "Once DNS (api/erp/order.saharabazaar.co.in) points here and ports 80/443 are open,"
echo "Caddy will fetch SSL automatically and the sites go live over https."
