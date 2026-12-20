#!/usr/bin/env bash
# Build both Next apps as static exports and publish to S3 + CloudFront.
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
ENV_FILE="$(dirname "${BASH_SOURCE[0]}")/../env/web.prod.env"
[ -f "$ENV_FILE" ] || die "Missing $ENV_FILE (copy from web.prod.env.example and set API URL)"
# shellcheck disable=SC1090
source "$ENV_FILE"
: "${NEXT_PUBLIC_ERP_API_URL:?set NEXT_PUBLIC_ERP_API_URL in web.prod.env}"

command -v npm >/dev/null || die "npm not found"

deploy_one() {
  local app_dir="$1" bucket="$2" dist_id="$3"
  say "Building $app_dir (static export)"
  ( cd "$ROOT/apps/$app_dir" && npm ci --silent && \
    STATIC_EXPORT=1 NEXT_PUBLIC_ERP_API_URL="$NEXT_PUBLIC_ERP_API_URL" npx next build )
  say "Syncing to s3://$bucket"
  aws s3 sync "$ROOT/apps/$app_dir/out/" "s3://$bucket/" --delete
  say "Invalidating CloudFront $dist_id"
  aws cloudfront create-invalidation --distribution-id "$dist_id" --paths "/*" >/dev/null
}

deploy_one "erp-admin"    "$(tf admin_bucket)"  "$(tf admin_cdn_id)"
deploy_one "order-portal" "$(tf portal_bucket)" "$(tf portal_cdn_id)"

say "Web deployed. Admin: https://$(tf admin_cdn_domain)  Portal: https://$(tf portal_cdn_domain)"
say "(Browse via your erp./order. hostnames once DNS + ACM validation are done.)"
