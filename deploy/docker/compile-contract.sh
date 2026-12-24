#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "${SCRIPT_DIR}"

if docker compose version >/dev/null 2>&1; then
  docker compose exec -T console /usr/local/bin/compile-contract.sh
elif command -v docker-compose >/dev/null 2>&1; then
  docker-compose exec -T console /usr/local/bin/compile-contract.sh
else
  echo "Docker Compose is required."
  exit 1
fi
