#!/usr/bin/env bash
# Apply Flyway migrations V001..V015 to the NEW empty RDS.
# The backend runs Flyway on boot (spring.flyway.enabled=true, ddl-auto=none),
# so migrating = starting the first task. This brings up one task, waits for a
# stable/healthy deployment, and shows the Flyway log lines.
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

CLUSTER="$(tf ecs_cluster)"
LOG_GROUP="/ecs/sahara-erp-backend"

say "Starting one backend task to apply migrations"
aws ecs update-service --cluster "$CLUSTER" --service backend --desired-count 1 >/dev/null

say "Waiting for the service to reach a stable, healthy state (Flyway runs on boot)"
aws ecs wait services-stable --cluster "$CLUSTER" --services backend

say "Recent Flyway log lines:"
STREAM="$(aws logs describe-log-streams --log-group-name "$LOG_GROUP" \
  --order-by LastEventTime --descending --max-items 1 \
  --query 'logStreams[0].logStreamName' --output text 2>/dev/null || true)"
if [ -n "${STREAM:-}" ] && [ "$STREAM" != "None" ]; then
  aws logs get-log-events --log-group-name "$LOG_GROUP" --log-stream-name "$STREAM" \
    --query 'events[].message' --output text | grep -i -E "flyway|migrat|schema" || \
    echo "(no Flyway lines matched; check full logs in CloudWatch: $LOG_GROUP)"
fi

say "Migrations applied. Now scale up:  aws ecs update-service --cluster $CLUSTER --service backend --desired-count 2"
