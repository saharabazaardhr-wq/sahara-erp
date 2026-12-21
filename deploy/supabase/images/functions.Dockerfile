# Supabase Edge Runtime with functions baked in.
# Phase 0: only the official `main` router (placeholder). Phase 2 adds the 26 real functions.
FROM supabase/edge-runtime:v1.82.0
COPY volumes/functions /home/deno/functions
