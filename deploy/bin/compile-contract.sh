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
bash contract2java.sh solidity -p com.trustchain.chain.contract -s contracts/solidity/FileEvidence.sol

mkdir -p "${ROOT_DIR}/backend/src/main/resources/abi"
mkdir -p "${ROOT_DIR}/backend/src/main/resources/bin"
mkdir -p "${ROOT_DIR}/contracts/compiled"

if [[ -f abi/FileEvidence.abi ]]; then
  cp abi/FileEvidence.abi "${ROOT_DIR}/backend/src/main/resources/abi/FileEvidence.abi"
  cp abi/FileEvidence.abi "${ROOT_DIR}/contracts/FileEvidence.abi"
  cp abi/FileEvidence.abi "${ROOT_DIR}/contracts/compiled/FileEvidence.abi"
fi

if [[ -f bin/FileEvidence.bin ]]; then
  cp bin/FileEvidence.bin "${ROOT_DIR}/backend/src/main/resources/bin/FileEvidence.bin"
  cp bin/FileEvidence.bin "${ROOT_DIR}/contracts/compiled/FileEvidence.bin"
fi

echo "Compiled artifacts copied to backend resources and contracts/compiled"
