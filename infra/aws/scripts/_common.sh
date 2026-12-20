#!/usr/bin/env bash
# Shared helpers. Reads Terraform outputs so scripts need no hard-coded IDs.
set -euo pipefail

TF_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../terraform" && pwd)"

tf()  { terraform -chdir="$TF_DIR" output -raw "$1"; }

REGION="$(tf region)"
export AWS_DEFAULT_REGION="$REGION"

say() { printf '\n\033[1;32m==> %s\033[0m\n' "$*"; }
die() { printf '\n\033[1;31mERROR: %s\033[0m\n' "$*" >&2; exit 1; }

command -v aws >/dev/null || die "aws CLI not found"
