#!/usr/bin/env bash
# Post-deploy smoke test against the live API.
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

API="${1:-https://api.saharabazaar.co.in}"

say "1) Health"
curl -fsS "$API/actuator/health" | grep -q '"status":"UP"' && echo "   UP" || die "health not UP"

say "2) OpenAPI reachable"
curl -fsS -o /dev/null -w '   HTTP %{http_code}\n' "$API/api/v1/openapi"

say "3) Products list (expect 200/401 depending on auth config)"
curl -fsS -o /dev/null -w '   HTTP %{http_code}\n' "$API/api/v1/products?size=1" || true

echo
say "Smoke checks done. For authenticated write paths (orders, GRN, journals),"
say "use a staff token from your OIDC provider and the flows in docs/architecture.md."
