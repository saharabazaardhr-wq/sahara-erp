#!/usr/bin/env bash
# Build the Spring Boot image and push to ECR, then roll the ECS service.
source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

BACKEND_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../backend" && pwd)"
ECR_URL="$(tf ecr_repository_url)"
REGISTRY="${ECR_URL%/*}"
TAG="${1:-latest}"
CLUSTER="$(tf ecs_cluster)"

command -v docker >/dev/null || die "docker not found"

say "Logging in to ECR ($REGISTRY)"
aws ecr get-login-password | docker login --username AWS --password-stdin "$REGISTRY"

say "Building image (Maven Central needed at build time)"
docker build -t "$ECR_URL:$TAG" "$BACKEND_DIR"

say "Pushing $ECR_URL:$TAG"
docker push "$ECR_URL:$TAG"

say "Forcing ECS rolling deployment"
aws ecs update-service --cluster "$CLUSTER" --service backend --force-new-deployment >/dev/null
say "Done. If this is the first push, scale up:  aws ecs update-service --cluster $CLUSTER --service backend --desired-count 2"
