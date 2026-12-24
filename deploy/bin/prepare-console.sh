#!/usr/bin/env bash
# Download and configure FISCO BCOS 3.x console on the chain server.
set -euo pipefail

CONSOLE_VERSION="${CONSOLE_VERSION:-v3.7.0}"
SERVER_IP="${SERVER_IP:-}"
RPC_PORT="${RPC_PORT:-20200}"
WORK_DIR="${WORK_DIR:-$(cd "$(dirname "$0")" && pwd)/fisco}"
DOWNLOAD_BASE="${DOWNLOAD_BASE:-https://github.com/FISCO-BCOS/console/releases/download}"

if [[ -z "${SERVER_IP}" ]]; then
  echo "SERVER_IP is required"
  exit 1
fi

if ! command -v java >/dev/null 2>&1; then
  echo "Java is required on the chain server to run the console."
  exit 1
fi

mkdir -p "${WORK_DIR}"
cd "${WORK_DIR}"

if [[ ! -d console ]]; then
  echo "Downloading console ${CONSOLE_VERSION} ..."
  curl -fL --retry 3 -o download_console.sh "${DOWNLOAD_BASE}/${CONSOLE_VERSION}/download_console.sh"
  bash download_console.sh -c "${CONSOLE_VERSION#v}"
fi

SDK_DIR="${WORK_DIR}/nodes/${SERVER_IP}/sdk"
if [[ ! -d "${SDK_DIR}" ]]; then
  echo "SDK certificates not found: ${SDK_DIR}"
  exit 1
fi

cp -n console/conf/config-example.toml console/conf/config.toml
cp -r "${SDK_DIR}/." console/conf/

if grep -q "127.0.0.1:20200" console/conf/config.toml; then
  sed -i.bak "s/127.0.0.1:20200/${SERVER_IP}:${RPC_PORT}/g" console/conf/config.toml
fi

CONTRACT_SRC="$(cd "$(dirname "$0")/../.." && pwd)/contracts/FileEvidence.sol"
if [[ -f "${CONTRACT_SRC}" ]]; then
  mkdir -p console/contracts/solidity
  cp "${CONTRACT_SRC}" console/contracts/solidity/FileEvidence.sol
fi

echo "Console is ready: ${WORK_DIR}/console"
echo "Start with: cd ${WORK_DIR}/console && OPENSSL_CONF=/dev/null bash start.sh"
echo "Then deploy: deploy FileEvidence"
