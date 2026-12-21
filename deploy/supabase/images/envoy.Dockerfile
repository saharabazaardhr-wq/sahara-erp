# Supabase API gateway (Envoy) with config baked in.
FROM envoyproxy/envoy:v1.39.6
COPY volumes/api/envoy/envoy.yaml           /etc/envoy/envoy.yaml
COPY volumes/api/envoy/cds.yaml             /etc/envoy/cds.yaml
COPY volumes/api/envoy/lds.template.yaml    /etc/envoy/lds.template.yaml
COPY volumes/api/envoy/docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh
ENTRYPOINT ["/bin/sh", "/docker-entrypoint.sh"]
