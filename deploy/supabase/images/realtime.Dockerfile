# Supabase Realtime with its entrypoint baked in.
# Image runs as a non-root user, so set the mode at COPY time (no RUN chmod).
FROM supabase/realtime:v2.190.20
COPY --chmod=0755 volumes/realtime/docker-entrypoint.sh /docker-entrypoint.sh
