#!/usr/bin/env bash
set -euo pipefail

SERVER_IP="${SERVER_IP:-}"
WORK_DIR="${WORK_DIR:-$(cd "$(dirname "$0")" && pwd)/fisco}"

if [[ -z "${SERVER_IP}" ]]; then
  echo "SERVER_IP is required"
  exit 1
fi

STOP_SCRIPT="${WORK_DIR}/nodes/${SERVER_IP}/stop_all.sh"
if [[ ! -f "${STOP_SCRIPT}" ]]; then
  echo "Stop script not found: ${STOP_SCRIPT}"
  exit 1
fi

bash "${STOP_SCRIPT}"
