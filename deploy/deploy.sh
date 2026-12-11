#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ $EUID -ne 0 ]]; then
  echo "Run with sudo on the ApexBank EC2 host."
  exit 1
fi
export AWS_DEFAULT_REGION=ap-southeast-2 AWS_PAGER=""
export ECR_REGISTRY=585259126329.dkr.ecr.ap-southeast-2.amazonaws.com
export IMAGE_TAG="${1:?Usage: deploy.sh FULL_GIT_COMMIT_SHA}"
if [[ ! "$IMAGE_TAG" =~ ^[0-9a-f]{40}$ ]]; then
  echo "Expected a full Git commit SHA."
  exit 1
fi
python3 deploy/prepare-env.py
docker compose -f compose.aws.yaml config --quiet
aws ecr get-login-password | docker login --username AWS --password-stdin "$ECR_REGISTRY"
docker compose -f compose.aws.yaml pull
docker compose -f compose.aws.yaml up -d --no-build
docker compose -f compose.aws.yaml ps
echo "Containers started. Verify application readiness and business operations separately."
