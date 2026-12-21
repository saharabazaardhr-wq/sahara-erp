# Supabase API gateway (Envoy) with config baked in.
# Image runs as a non-root user, so set the mode at COPY time (no RUN chmod).
FROM envoyproxy/envoy:v1.39.6
COPY volumes/api/envoy/envoy.yaml        /etc/envoy/envoy.yaml
COPY volumes/api/envoy/cds.yaml          /etc/envoy/cds.yaml
COPY volumes/api/envoy/lds.template.yaml /etc/envoy/lds.template.yaml
COPY --chmod=0755 volumes/api/envoy/docker-entrypoint.sh /docker-entrypoint.sh
ENTRYPOINT ["/bin/sh", "/docker-entrypoint.sh"]
