#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "${SCRIPT_DIR}"

# Ubuntu 22.04+ ships OpenSSL 3 config. The console bundles OpenSSL 1.1 and
# otherwise prints: [libproviders.so: cannot open shared object file]
export OPENSSL_CONF="${OPENSSL_CONF:-/dev/null}"

if docker compose version >/dev/null 2>&1; then
  docker compose exec -e OPENSSL_CONF="${OPENSSL_CONF}" -it console bash start.sh
elif command -v docker-compose >/dev/null 2>&1; then
  docker-compose exec -e OPENSSL_CONF="${OPENSSL_CONF}" console bash start.sh
else
  echo "Docker Compose is required."
  exit 1
fi
