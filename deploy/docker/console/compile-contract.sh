#!/usr/bin/env bash
set -euo pipefail

CONSOLE_DIR="${CONSOLE_DIR:-/opt/console}"
CONTRACT_SRC="${CONTRACT_SRC:-/contracts/FileEvidence.sol}"
ABI_OUT_DIR="${ABI_OUT_DIR:-/out/abi}"
BIN_OUT_DIR="${BIN_OUT_DIR:-/out/bin}"
CONTRACT_ABI_OUT="${CONTRACT_ABI_OUT:-/out/contracts}"

if [[ ! -f "${CONTRACT_SRC}" ]]; then
  echo "Contract source not found: ${CONTRACT_SRC}"
  exit 1
fi

mkdir -p "${CONSOLE_DIR}/contracts/solidity" "${ABI_OUT_DIR}" "${BIN_OUT_DIR}" "${CONTRACT_ABI_OUT}"
cp "${CONTRACT_SRC}" "${CONSOLE_DIR}/contracts/solidity/FileEvidence.sol"

cd "${CONSOLE_DIR}"
bash contract2java.sh solidity -p com.trustchain.chain.contract -s contracts/solidity/FileEvidence.sol

if [[ -f abi/FileEvidence.abi ]]; then
  cp abi/FileEvidence.abi "${ABI_OUT_DIR}/FileEvidence.abi"
  cp abi/FileEvidence.abi "${CONTRACT_ABI_OUT}/FileEvidence.abi"
fi

if [[ -f bin/FileEvidence.bin ]]; then
  cp bin/FileEvidence.bin "${BIN_OUT_DIR}/FileEvidence.bin"
fi

echo "Compiled FileEvidence ABI and BIN."
