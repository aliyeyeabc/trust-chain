#!/usr/bin/env bash
set -euo pipefail

SERVER_IP="${SERVER_IP:-}"
WORK_DIR="${WORK_DIR:-$(cd "$(dirname "$0")" && pwd)/fisco}"

if [[ -z "${SERVER_IP}" ]]; then
  echo "SERVER_IP is required"
  exit 1
fi

START_SCRIPT="${WORK_DIR}/nodes/${SERVER_IP}/start_all.sh"
if [[ ! -f "${START_SCRIPT}" ]]; then
  echo "Start script not found: ${START_SCRIPT}"
  echo "Run deploy-private-chain.sh first."
  exit 1
fi

bash "${START_SCRIPT}"
