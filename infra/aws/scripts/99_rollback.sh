#!/usr/bin/env bash
# Rollback helpers. The ERP is isolated, so rollback = stop using the new stack.
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

CLUSTER="$(tf ecs_cluster)"

case "${1:-}" in
  stop)
    say "Scaling backend to 0 (stops serving; data preserved)"
    aws ecs update-service --cluster "$CLUSTER" --service backend --desired-count 0 >/dev/null
    ;;
  restore)
    SNAP="${2:?usage: 99_rollback.sh restore <snapshot-id>}"
    say "Restore snapshot $SNAP into a NEW instance, then repoint (manual, safe):"
    echo "  aws rds restore-db-instance-from-db-snapshot \\"
    echo "    --db-instance-identifier sahara-erp-restore \\"
    echo "    --db-snapshot-identifier $SNAP"
    echo "  # verify, then update DB_URL and redeploy"
    ;;
  *)
    echo "usage: 99_rollback.sh stop                 # scale backend to 0"
    echo "       99_rollback.sh restore <snapshot>   # restore DB from a snapshot"
    ;;
esac
