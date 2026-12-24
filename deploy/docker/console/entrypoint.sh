#!/usr/bin/env bash
set -euo pipefail

CONSOLE_DIR="${CONSOLE_DIR:-/opt/console}"
SDK_DIR="${SDK_DIR:-/sdk}"
CONTRACT_SRC="${CONTRACT_SRC:-/contracts/FileEvidence.sol}"
NODE_PEER="${NODE_PEER:-node0:20200}"
export OPENSSL_CONF="${OPENSSL_CONF:-/dev/null}"

if [[ ! -d "${SDK_DIR}" ]]; then
  echo "SDK certificates not found: ${SDK_DIR}"
  exit 1
fi

mkdir -p "${CONSOLE_DIR}/conf" "${CONSOLE_DIR}/contracts/solidity"
cp -n "${CONSOLE_DIR}/conf/config-example.toml" "${CONSOLE_DIR}/conf/config.toml"
cp -a "${SDK_DIR}/." "${CONSOLE_DIR}/conf/"

if grep -q 'peers[[:space:]]*=' "${CONSOLE_DIR}/conf/config.toml"; then
  sed -i -E "s|peers[[:space:]]*=[[:space:]]*\[.*\]|peers = [\"${NODE_PEER}\"]|" "${CONSOLE_DIR}/conf/config.toml"
fi

if [[ -f "${CONTRACT_SRC}" ]]; then
  cp "${CONTRACT_SRC}" "${CONSOLE_DIR}/contracts/solidity/FileEvidence.sol"
fi

cd "${CONSOLE_DIR}"
exec "$@"
