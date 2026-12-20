#!/usr/bin/env bash
# Take an on-demand RDS snapshot before any cutover or re-import (runbook §3).
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

DB_ID="$(aws rds describe-db-instances \
  --query "DBInstances[?starts_with(DBInstanceIdentifier,'sahara-erp')].DBInstanceIdentifier | [0]" \
  --output text)"
[ -n "$DB_ID" ] && [ "$DB_ID" != "None" ] || die "ERP RDS instance not found"

STAMP="$(date -u +%Y%m%d-%H%M%S)"
SNAP="${DB_ID}-manual-${STAMP}"

say "Creating snapshot $SNAP of $DB_ID"
aws rds create-db-snapshot --db-instance-identifier "$DB_ID" --db-snapshot-identifier "$SNAP"
aws rds wait db-snapshot-available --db-snapshot-identifier "$SNAP"
say "Snapshot ready: $SNAP"
