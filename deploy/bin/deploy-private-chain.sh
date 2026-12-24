#!/usr/bin/env bash
# Deploy a single-group FISCO BCOS 3.x Air private chain on a Linux server.
# This script is meant to be copied to the chain server and executed there.
# It does not install packages on the developer machine.

set -euo pipefail

CHAIN_VERSION="${CHAIN_VERSION:-v3.17.1}"
NODE_COUNT="${NODE_COUNT:-4}"
SERVER_IP="${SERVER_IP:-}"
P2P_START_PORT="${P2P_START_PORT:-30300}"
RPC_START_PORT="${RPC_START_PORT:-20200}"
WORK_DIR="${WORK_DIR:-$(cd "$(dirname "$0")" && pwd)/fisco}"
DOWNLOAD_BASE="${DOWNLOAD_BASE:-https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download}"
GITEE_BASE="${GITEE_BASE:-https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download}"

if [[ -z "${SERVER_IP}" ]]; then
  echo "SERVER_IP is required, for example: SERVER_IP=10.0.0.8 bash deploy/bin/deploy-private-chain.sh"
  exit 1
fi

need_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing command: $1"
    echo "Install it on the chain server first. This repository does not install system packages."
    exit 1
  fi
}

need_cmd curl
need_cmd bash
need_cmd openssl

mkdir -p "${WORK_DIR}"
cd "${WORK_DIR}"

download() {
  local url="$1"
  local output="$2"
  if curl -fL --retry 3 --retry-delay 2 -o "${output}" "${url}"; then
    return 0
  fi
  return 1
}

if [[ ! -f build_chain.sh ]]; then
  echo "Downloading build_chain.sh ${CHAIN_VERSION} ..."
  if ! download "${DOWNLOAD_BASE}/${CHAIN_VERSION}/build_chain.sh" build_chain.sh; then
    echo "GitHub download failed, trying Gitee ..."
    download "${GITEE_BASE}/${CHAIN_VERSION}/build_chain.sh" build_chain.sh
  fi
  chmod u+x build_chain.sh
fi

if [[ -d "nodes/${SERVER_IP}" ]]; then
  echo "Chain directory already exists: ${WORK_DIR}/nodes/${SERVER_IP}"
  echo "Skip generation. Use start-chain.sh to start nodes."
  exit 0
fi

echo "Building ${NODE_COUNT}-node Air chain at ${SERVER_IP} ..."
bash build_chain.sh \
  -v "${CHAIN_VERSION}" \
  -l "${SERVER_IP}:${NODE_COUNT}" \
  -p "${P2P_START_PORT},${RPC_START_PORT}" \
  -o nodes

echo
echo "Chain files generated in ${WORK_DIR}/nodes/${SERVER_IP}"
echo "SDK certificates: ${WORK_DIR}/nodes/${SERVER_IP}/sdk"
echo "Start with: SERVER_IP=${SERVER_IP} bash start-chain.sh"
echo "Open RPC ports ${RPC_START_PORT}-$((RPC_START_PORT + NODE_COUNT - 1)) for the backend SDK."
