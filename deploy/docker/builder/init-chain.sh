#!/usr/bin/env bash
# Generate a 4-node FISCO BCOS Air chain and rewrite configs for Docker bridge networking.
set -euo pipefail

CHAIN_VERSION="${CHAIN_VERSION:-v3.17.1}"
NODE_COUNT="${NODE_COUNT:-4}"
DATA_DIR="${DATA_DIR:-/data}"
CHAIN_IP="${CHAIN_IP:-127.0.0.1}"
DOWNLOAD_BASE="${DOWNLOAD_BASE:-https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download}"
GITEE_BASE="${GITEE_BASE:-https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download}"

# Static addresses must match docker-compose.yml.
NODE_IPS=(
  "${NODE0_IP:-172.28.0.11}"
  "${NODE1_IP:-172.28.0.12}"
  "${NODE2_IP:-172.28.0.13}"
  "${NODE3_IP:-172.28.0.14}"
)

if [[ "${NODE_COUNT}" -ne 4 ]]; then
  echo "Docker deployment currently supports NODE_COUNT=4."
  exit 1
fi

mkdir -p "${DATA_DIR}"
cd "${DATA_DIR}"

if [[ -f .initialized && -d nodes/node0 && -d sdk ]]; then
  echo "Chain files already exist in ${DATA_DIR}. Skip generation."
  exit 0
fi

download() {
  local url="$1"
  local output="$2"
  curl -fL --retry 3 --retry-delay 2 -o "${output}" "${url}"
}

if [[ ! -f build_chain.sh ]]; then
  echo "Downloading build_chain.sh ${CHAIN_VERSION} ..."
  if ! download "${DOWNLOAD_BASE}/${CHAIN_VERSION}/build_chain.sh" build_chain.sh; then
    echo "GitHub download failed, trying Gitee ..."
    download "${GITEE_BASE}/${CHAIN_VERSION}/build_chain.sh" build_chain.sh
  fi
  chmod u+x build_chain.sh
fi

echo "Generating ${NODE_COUNT}-node chain files ..."
bash build_chain.sh \
  -v "${CHAIN_VERSION}" \
  -l "${CHAIN_IP}:${NODE_COUNT}" \
  -p "30300,20200" \
  -o generated

SRC_DIR="${DATA_DIR}/generated/${CHAIN_IP}"
if [[ ! -d "${SRC_DIR}/node0" || ! -d "${SRC_DIR}/sdk" ]]; then
  echo "Chain generation failed: ${SRC_DIR}"
  exit 1
fi

peers=""
for i in $(seq 0 $((NODE_COUNT - 1))); do
  if [[ -n "${peers}" ]]; then
    peers="${peers},"
  fi
  peers="${peers}\"${NODE_IPS[$i]}:30300\""
done
nodes_json="{\"nodes\":[${peers}]}"

rm -rf "${DATA_DIR}/nodes" "${DATA_DIR}/sdk"
mkdir -p "${DATA_DIR}/nodes"
cp -a "${SRC_DIR}/sdk" "${DATA_DIR}/sdk"

for i in $(seq 0 $((NODE_COUNT - 1))); do
  src="${SRC_DIR}/node${i}"
  dest="${DATA_DIR}/nodes/node${i}"
  mkdir -p "${dest}"
  cp -a "${src}/." "${dest}/"

  # Each container listens on the same internal ports; host ports are mapped by Compose.
  sed -i "s/listen_port=$((30300 + i))/listen_port=30300/" "${dest}/config.ini"
  sed -i "s/listen_port=$((20200 + i))/listen_port=20200/" "${dest}/config.ini"
  printf '%s\n' "${nodes_json}" > "${dest}/nodes.json"
done

touch "${DATA_DIR}/.initialized"
echo "Chain files ready in ${DATA_DIR}"
echo "SDK certificates: ${DATA_DIR}/sdk"
