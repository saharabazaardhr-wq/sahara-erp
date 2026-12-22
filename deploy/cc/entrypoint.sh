#!/bin/sh
set -e
H=/usr/share/nginx/html
mkdir -p "$H"
# Start clean so files removed from the DB (deleted modules) don't linger on restart.
rm -rf "$H"/* 2>/dev/null || true

echo "[cc] fetching app files from $DL_URL ..."
curl -sS --fail --max-time 60 -X POST "$DL_URL" \
  -H "apikey: $SERVICE" -H "Authorization: Bearer $SERVICE" \
  -H "Content-Type: application/json" -d '{}' -o /tmp/files.json

node /repoint.js /tmp/files.json "$H"

# PWA / favicon icons — copied from the current live site so the look is unchanged.
for ic in icon-192.png icon-512.png icon-maskable-512.png favicon.png apple-touch-icon.png; do
  curl -sS --max-time 30 -o "$H/$ic" "$ICON_SRC/$ic" 2>/dev/null || echo "[cc] icon $ic skipped"
done

echo "[cc] serving $(ls "$H" | wc -l) files on :80"
exec nginx -g 'daemon off;'
