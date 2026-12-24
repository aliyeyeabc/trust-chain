#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "${SCRIPT_DIR}"

export OPENSSL_CONF="${OPENSSL_CONF:-/dev/null}"

if docker compose version >/dev/null 2>&1; then
  docker compose exec -e OPENSSL_CONF="${OPENSSL_CONF}" -T console /usr/local/bin/compile-contract.sh
elif command -v docker-compose >/dev/null 2>&1; then
  docker-compose exec -e OPENSSL_CONF="${OPENSSL_CONF}" -T console /usr/local/bin/compile-contract.sh
else
  echo "Docker Compose is required."
  exit 1
fi
