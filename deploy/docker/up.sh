#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "${SCRIPT_DIR}"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required."
  exit 1
fi

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "Docker Compose is required."
  exit 1
fi

missing=0
need_file() {
  local file="$1"
  local url="$2"
  if [[ ! -f "${SCRIPT_DIR}/${file}" ]]; then
    echo "Missing ${SCRIPT_DIR}/${file}"
    echo "Download: ${url}"
    missing=1
  else
    echo "Found local package: ${file}"
  fi
}

case "$(uname -m)" in
  aarch64|arm64)
    need_file "fisco-bcos-linux-aarch64.tar.gz" \
      "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.17.1/fisco-bcos-linux-aarch64.tar.gz"
    ;;
  x86_64)
    need_file "fisco-bcos-linux-x86_64.tar.gz" \
      "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.17.1/fisco-bcos-linux-x86_64.tar.gz"
    ;;
  *)
    echo "Unsupported architecture: $(uname -m)"
    exit 1
    ;;
esac

need_file "build_chain.sh" \
  "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.17.1/build_chain.sh"
need_file "console.tar.gz" \
  "https://github.com/FISCO-BCOS/console/releases/download/v3.7.0/console.tar.gz"

if [[ "${missing}" -ne 0 ]]; then
  echo "Place the missing files in ${SCRIPT_DIR} and retry."
  exit 1
fi

"${COMPOSE[@]}" up -d --build

echo "Waiting for contract compilation ..."
for _ in $(seq 1 90); do
  status="$("${COMPOSE[@]}" ps -a --format '{{.Service}} {{.Status}}' | awk '$1=="contract-compile"{print $0}')"
  if echo "${status}" | grep -qi 'exited (0)'; then
    break
  fi
  if echo "${status}" | grep -qi 'exited'; then
    echo "Contract compilation failed."
    "${COMPOSE[@]}" logs contract-compile
    exit 1
  fi
  sleep 2
done

if ! "${COMPOSE[@]}" ps -a --format '{{.Service}} {{.Status}}' | grep -qi 'contract-compile exited (0)'; then
  echo "Timed out waiting for contract compilation."
  "${COMPOSE[@]}" logs contract-compile
  exit 1
fi

echo
echo "FISCO BCOS nodes and console are running."
echo "RPC: 127.0.0.1:${RPC_START_PORT:-20200}"
echo "SDK certificates: ${SCRIPT_DIR}/data/sdk"
echo "Open console: bash console.sh"
echo "Backend config template: ${SCRIPT_DIR}/config.toml.example"
