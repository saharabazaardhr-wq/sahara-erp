# Caddy with the Sahara routing config baked in (so no bind-mount needed on the VPS).
FROM caddy:2-alpine
COPY Caddyfile /etc/caddy/Caddyfile
