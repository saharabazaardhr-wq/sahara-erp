# Sahara Bazaar Control Center — self-hosted static app server.
# On start it pulls the ~130 app files from the VPS Supabase (api_dl_get),
# repoints the Supabase URL/key to the VPS, and serves them with nginx.
FROM node:20-alpine
RUN apk add --no-cache nginx curl
COPY repoint.js /repoint.js
COPY nginx.conf /etc/nginx/nginx.conf
COPY entrypoint.sh /entrypoint.sh
RUN chmod +x /entrypoint.sh && mkdir -p /usr/share/nginx/html /run/nginx
EXPOSE 80
ENTRYPOINT ["/entrypoint.sh"]
