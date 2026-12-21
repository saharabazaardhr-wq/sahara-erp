# Supabase Realtime with its entrypoint baked in.
FROM supabase/realtime:v2.190.20
COPY volumes/realtime/docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh
