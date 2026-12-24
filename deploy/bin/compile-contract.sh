#!/usr/bin/env bash
# Compile FileEvidence.sol with the FISCO BCOS console toolchain on the chain server.
set -euo pipefail

WORK_DIR="${WORK_DIR:-$(cd "$(dirname "$0")" && pwd)/fisco}"
ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
CONSOLE_DIR="${WORK_DIR}/console"
CONTRACT_SRC="${ROOT_DIR}/contracts/FileEvidence.sol"

if [[ ! -x "${CONSOLE_DIR}/contract2java.sh" && ! -f "${CONSOLE_DIR}/contract2java.sh" ]]; then
  echo "Console not found. Run prepare-console.sh first."
  exit 1
fi

mkdir -p "${CONSOLE_DIR}/contracts/solidity"
cp "${CONTRACT_SRC}" "${CONSOLE_DIR}/contracts/solidity/FileEvidence.sol"

cd "${CONSOLE_DIR}"
export OPENSSL_CONF="${OPENSSL_CONF:-/dev/null}"
# -n skips optional EVM parallel analysis, which is not required for ABI/BIN.
bash contract2java.sh solidity -n -p com.trustchain.chain.contract -s contracts/solidity/FileEvidence.sol

if [[ ! -f abi/FileEvidence.abi || ! -f bin/FileEvidence.bin ]]; then
  echo "Compile failed: FileEvidence ABI or BIN was not generated."
  exit 1
fi

mkdir -p "${ROOT_DIR}/backend/src/main/resources/abi"
mkdir -p "${ROOT_DIR}/backend/src/main/resources/bin"
mkdir -p "${ROOT_DIR}/contracts/compiled"

cp abi/FileEvidence.abi "${ROOT_DIR}/backend/src/main/resources/abi/FileEvidence.abi"
cp abi/FileEvidence.abi "${ROOT_DIR}/contracts/FileEvidence.abi"
cp abi/FileEvidence.abi "${ROOT_DIR}/contracts/compiled/FileEvidence.abi"
cp bin/FileEvidence.bin "${ROOT_DIR}/backend/src/main/resources/bin/FileEvidence.bin"
cp bin/FileEvidence.bin "${ROOT_DIR}/contracts/compiled/FileEvidence.bin"

echo "Compiled artifacts copied to backend resources and contracts/compiled"
