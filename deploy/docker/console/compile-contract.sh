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
# -n skips optional EVM parallel analysis. That step needs bzip2 and extra tools,
# and is not required to produce ABI/BIN or to deploy the contract.
bash contract2java.sh solidity -n -p com.trustchain.chain.contract -s contracts/solidity/FileEvidence.sol

if [[ ! -f abi/FileEvidence.abi || ! -f bin/FileEvidence.bin ]]; then
  echo "Compile failed: FileEvidence ABI or BIN was not generated."
  exit 1
fi

cp abi/FileEvidence.abi "${ABI_OUT_DIR}/FileEvidence.abi"
cp abi/FileEvidence.abi "${CONTRACT_ABI_OUT}/FileEvidence.abi"
cp bin/FileEvidence.bin "${BIN_OUT_DIR}/FileEvidence.bin"

echo "Compiled FileEvidence ABI and BIN."
